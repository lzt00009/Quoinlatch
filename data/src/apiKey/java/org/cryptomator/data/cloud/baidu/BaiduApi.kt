/*
 * Unofficial fork of Cryptomator for Android (GPLv3). See LICENSE.txt.
 * Baidu Netdisk (PCS / xpan) client. Tokens are request parameters and are not logged.
 */
package org.cryptomator.data.cloud.baidu

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.IOException
import java.io.OutputStream
import java.security.MessageDigest
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

internal class BaiduApi @JvmOverloads constructor(
	private val http: OkHttpClient,
	private val xpanBase: String = DEFAULT_XPAN,
	private val pcsUploadBase: String = DEFAULT_PCS
) {

	@Throws(IOException::class)
	fun userInfo(accessToken: String): BaiduUser {
		val url = "$xpanBase/nas".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "uinfo") //
			.addQueryParameter("access_token", accessToken) //
			.build()
		return parse(execute(Request.Builder().url(url).get()), BaiduUser::class.java)
	}

	@Throws(IOException::class)
	fun list(accessToken: String, dir: String, start: Int): BaiduListPage {
		val url = "$xpanBase/file".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "list") //
			.addQueryParameter("dir", dir) //
			.addQueryParameter("order", "name") //
			.addQueryParameter("start", start.toString()) //
			.addQueryParameter("limit", PAGE_SIZE.toString()) //
			.addQueryParameter("folder", "0") //
			.addQueryParameter("access_token", accessToken) //
			.build()
		val page = parse(execute(Request.Builder().url(url).get()), BaiduListPage::class.java)
		requireOk(page.errno)
		return page
	}

	@Throws(IOException::class)
	fun createFolder(accessToken: String, path: String) {
		val body = FormBody.Builder() //
			.add("path", path) //
			.add("isdir", "1") //
			.add("size", "0") //
			.add("rtype", "1") //
			.build()
		val url = "$xpanBase/file".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "create") //
			.addQueryParameter("access_token", accessToken) //
			.build()
		val created = parse(execute(Request.Builder().url(url).post(body)), BaiduCreateResult::class.java)
		requireOk(created.errno)
	}

	@Throws(IOException::class)
	fun manage(accessToken: String, opera: String, fileListJson: String) {
		val body = FormBody.Builder() //
			.add("async", "0") //
			.add("filelist", fileListJson) //
			.build()
		val url = "$xpanBase/file".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "filemanager") //
			.addQueryParameter("opera", opera) //
			.addQueryParameter("access_token", accessToken) //
			.build()
		val result = parse(execute(Request.Builder().url(url).post(body)), BaiduManageResult::class.java)
		requireOk(result.errno)
		val failed = result.info?.firstOrNull { it.errno != 0 }
		if (failed != null) {
			requireOk(failed.errno)
		}
	}

	/**
	 * Uploads [bytes] with the precreate / superfile2 / create sequence. Block size is 4 MiB, which is what PCS documents.
	 */
	@Throws(IOException::class)
	fun upload(accessToken: String, path: String, bytes: ByteArray, replace: Boolean): BaiduItem {
		val blocks = md5Blocks(bytes)
		val precreate = precreate(accessToken, path, bytes.size.toLong(), blocks, replace)
		if (precreate.returnType != RAPID_UPLOAD) {
			val pending = precreate.blockList ?: blocks.indices.toList()
			pending.forEach { index ->
				val start = index * BLOCK_SIZE
				val end = minOf(start + BLOCK_SIZE, bytes.size)
				uploadPart(accessToken, path, precreate.uploadId ?: throw BaiduApiException(2, 0), index, bytes.copyOfRange(start, end))
			}
		}
		val created = createFile(accessToken, path, bytes.size.toLong(), precreate.uploadId, blocks, replace)
		requireOk(created.errno)
		return BaiduItem(created.fsId, created.path ?: path, created.name ?: path.substringAfterLast('/'), 0, bytes.size.toLong(), created.mtime)
	}

	@Throws(IOException::class)
	fun download(accessToken: String, fsId: Long, sink: OutputStream) {
		val url = "$xpanBase/multimedia".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "filemetas") //
			.addQueryParameter("fsids", "[$fsId]") //
			.addQueryParameter("dlink", "1") //
			.addQueryParameter("access_token", accessToken) //
			.build()
		val metas = parse(execute(Request.Builder().url(url).get()), BaiduListPage::class.java)
		requireOk(metas.errno)
		val dlink = metas.list.firstOrNull()?.dlink ?: throw BaiduApiException(-9, 0)
		val download = dlink.toHttpUrl().newBuilder().addQueryParameter("access_token", accessToken).build()
		val response = execute(
			Request.Builder() //
				.url(download) //
				.header("User-Agent", DLINK_USER_AGENT) //
				.get()
		)
		response.use {
			if (!it.isSuccessful) {
				throw apiException(it.code, it.body?.string().orEmpty())
			}
			it.body?.byteStream()?.use { input -> input.copyTo(sink) } ?: throw BaiduApiException(-9, it.code)
		}
	}

	@Throws(IOException::class)
	private fun precreate(accessToken: String, path: String, size: Long, blocks: List<String>, replace: Boolean): BaiduPrecreate {
		val body = FormBody.Builder() //
			.add("path", path) //
			.add("size", size.toString()) //
			.add("isdir", "0") //
			.add("autoinit", "1") //
			.add("rtype", if (replace) "3" else "1") //
			.add("block_list", gson.toJson(blocks)) //
			.build()
		val url = "$xpanBase/file".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "precreate") //
			.addQueryParameter("access_token", accessToken) //
			.build()
		val result = parse(execute(Request.Builder().url(url).post(body)), BaiduPrecreate::class.java)
		requireOk(result.errno)
		return result
	}

	@Throws(IOException::class)
	private fun uploadPart(accessToken: String, path: String, uploadId: String, partSeq: Int, bytes: ByteArray) {
		val url = pcsUploadBase.toHttpUrl().newBuilder() //
			.addQueryParameter("method", "upload") //
			.addQueryParameter("access_token", accessToken) //
			.addQueryParameter("type", "tmpfile") //
			.addQueryParameter("path", path) //
			.addQueryParameter("uploadid", uploadId) //
			.addQueryParameter("partseq", partSeq.toString()) //
			.build()
		val body = MultipartBody.Builder() //
			.setType(MultipartBody.FORM) //
			.addFormDataPart("file", "part", bytes.toRequestBody(OCTET)) //
			.build()
		val result = parse(execute(Request.Builder().url(url).post(body)), BaiduUploadPart::class.java)
		if (result.md5.isNullOrEmpty() && result.errno != 0) {
			requireOk(result.errno)
		}
	}

	@Throws(IOException::class)
	private fun createFile(accessToken: String, path: String, size: Long, uploadId: String?, blocks: List<String>, replace: Boolean): BaiduCreateResult {
		val form = FormBody.Builder() //
			.add("path", path) //
			.add("size", size.toString()) //
			.add("isdir", "0") //
			.add("rtype", if (replace) "3" else "1") //
			.add("block_list", gson.toJson(blocks))
		if (uploadId != null) {
			form.add("uploadid", uploadId)
		}
		val url = "$xpanBase/file".toHttpUrl().newBuilder() //
			.addQueryParameter("method", "create") //
			.addQueryParameter("access_token", accessToken) //
			.build()
		return parse(execute(Request.Builder().url(url).post(form.build())), BaiduCreateResult::class.java)
	}

	@Throws(IOException::class)
	private fun execute(request: Request.Builder): Response {
		return http.newCall(request.build()).execute()
	}

	@Throws(IOException::class)
	private fun <T> parse(response: Response, type: Class<T>): T {
		response.use {
			val body = it.body?.string().orEmpty()
			if (!it.isSuccessful) {
				throw apiException(it.code, body)
			}
			return gson.fromJson(body, type) ?: throw BaiduApiException(2, it.code)
		}
	}

	@Throws(BaiduApiException::class)
	private fun requireOk(errno: Int) {
		if (errno != 0) {
			throw BaiduApiException(errno, 200)
		}
	}

	companion object {

		const val DEFAULT_XPAN = "https://pan.baidu.com/rest/2.0/xpan"
		const val DEFAULT_PCS = "https://d.pcs.baidu.com/rest/2.0/pcs/superfile2"
		const val PAGE_SIZE = 1000
		const val BLOCK_SIZE = 4 * 1024 * 1024
		const val RAPID_UPLOAD = 2

		/**
		 * Baidu rejects a dlink download unless the client sends this user agent.
		 */
		const val DLINK_USER_AGENT = "pan.baidu.com"
		private val OCTET = "application/octet-stream".toMediaType()
		val gson: Gson = Gson()

		fun md5Blocks(bytes: ByteArray): List<String> {
			if (bytes.isEmpty()) {
				return listOf(md5(ByteArray(0)))
			}
			val blocks = ArrayList<String>()
			var offset = 0
			while (offset < bytes.size) {
				val end = minOf(offset + BLOCK_SIZE, bytes.size)
				blocks.add(md5(bytes.copyOfRange(offset, end)))
				offset = end
			}
			return blocks
		}

		fun md5(bytes: ByteArray): String {
			val digest = MessageDigest.getInstance("MD5").digest(bytes)
			return digest.joinToString("") { "%02x".format(it) }
		}

		fun apiException(statusCode: Int, body: String): BaiduApiException {
			val errno = runCatching { gson.fromJson(body, Errno::class.java)?.errno }.getOrNull() ?: 0
			return BaiduApiException(errno, statusCode)
		}
	}
}

internal class BaiduApiException(val errno: Int, val statusCode: Int) : IOException("Baidu request failed") {

	val isAuthenticationError: Boolean
		get() = errno == -6 || errno == 111 || statusCode == 401

	val isNotFound: Boolean
		get() = errno == -9 || errno == 31066

	val isConflict: Boolean
		get() = errno == -8 || errno == 31061
}

internal data class BaiduUser(
	val errno: Int = 0,
	@SerializedName("baidu_name") val baiduName: String? = null,
	@SerializedName("netdisk_name") val netdiskName: String? = null,
	val uk: Long = 0
)

internal data class BaiduListPage(
	val errno: Int = 0,
	val list: List<BaiduItem> = emptyList()
)

internal data class BaiduItem(
	@SerializedName("fs_id") val fsId: Long = 0,
	val path: String = "",
	@SerializedName("server_filename") val name: String = "",
	val isdir: Int = 0,
	val size: Long = 0,
	@SerializedName("server_mtime") val mtime: Long = 0,
	val dlink: String? = null
) {
	val folder: Boolean
		get() = isdir == 1
}

internal data class BaiduCreateResult(
	val errno: Int = 0,
	@SerializedName("fs_id") val fsId: Long = 0,
	val path: String? = null,
	val name: String? = null,
	val mtime: Long = 0
)

internal data class BaiduPrecreate(
	val errno: Int = 0,
	@SerializedName("uploadid") val uploadId: String? = null,
	@SerializedName("return_type") val returnType: Int = 1,
	@SerializedName("block_list") val blockList: List<Int>? = null
)

internal data class BaiduUploadPart(
	val errno: Int = 0,
	val md5: String? = null
)

internal data class BaiduManageResult(
	val errno: Int = 0,
	val info: List<BaiduManageInfo>? = null
)

internal data class BaiduManageInfo(
	val errno: Int = 0,
	val path: String? = null
)

private data class Errno(val errno: Int = 0)
