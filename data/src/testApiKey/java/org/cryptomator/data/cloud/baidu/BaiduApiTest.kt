package org.cryptomator.data.cloud.baidu

import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.CoreMatchers.containsString
import org.hamcrest.CoreMatchers.not
import org.hamcrest.MatcherAssert.assertThat
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

class BaiduApiTest {

	private val script = ScriptedHttp()
	private val http = OkHttpClient.Builder().addInterceptor(script).build()
	private val api = BaiduApi(http, "https://pan.baidu.com/rest/2.0/xpan", "https://d.pcs.baidu.com/rest/2.0/pcs/superfile2")
	private val oauth = BaiduOAuth(http, "app-key", "app-secret", BaiduOAuth.REDIRECT_URI, "https://openapi.baidu.com/oauth/2.0/token")

	@Test
	fun testListReadsTheDirectoryContract() {
		script.add(200, """{"errno":0,"list":[{"fs_id":11,"path":"/Vault","server_filename":"Vault","isdir":1,"size":0,"server_mtime":1700000000},{"fs_id":12,"path":"/Vault/masterkey.cryptomator","server_filename":"masterkey.cryptomator","isdir":0,"size":430,"server_mtime":1700000001}]}""")

		val page = api.list("access-token", "/Vault", 0)

		assertThat(page.list.size, `is`(2))
		assertThat(page.list[0].folder, `is`(true))
		assertThat(page.list[1].name, `is`("masterkey.cryptomator"))
		assertThat(page.list[1].size, `is`(430L))
		assertThat(script.urls.single(), containsString("method=list"))
		assertThat(script.urls.single(), containsString("dir=%2FVault"))
		assertThat(script.urls.single(), containsString("access_token=access-token"))
	}

	@Test
	fun testCreateFolderPostsThePath() {
		script.add(200, """{"errno":0,"fs_id":9,"path":"/Vault"}""")

		api.createFolder("access-token", "/Vault")

		assertThat(script.urls.single(), containsString("method=create"))
		assertThat(script.bodies.single(), containsString("path=%2FVault"))
		assertThat(script.bodies.single(), containsString("isdir=1"))
	}

	@Test
	fun testNameClashIsAConflict() {
		script.add(200, """{"errno":-8}""")

		val error = assertThrows(BaiduApiException::class.java) { api.createFolder("access-token", "/Vault") }

		assertThat(error.isConflict, `is`(true))
		assertThat(error.message, not(containsString("/Vault")))
	}

	@Test
	fun testAuthenticationErrnoIsAnAuthenticationError() {
		script.add(200, """{"errno":-6}""")

		val error = assertThrows(BaiduApiException::class.java) { api.list("expired", "/", 0) }

		assertThat(error.isAuthenticationError, `is`(true))
	}

	@Test
	fun testMissingFileIsNotFound() {
		script.add(200, """{"errno":-9}""")

		val error = assertThrows(BaiduApiException::class.java) { api.list("access-token", "/missing", 0) }

		assertThat(error.isNotFound, `is`(true))
	}

	@Test
	fun testUploadUsesPrecreateSuperfileAndCreate() {
		script.add(200, """{"errno":0,"uploadid":"upload-1","return_type":1,"block_list":[0]}""")
		script.add(200, """{"md5":"abc","errno":0}""")
		script.add(200, """{"errno":0,"fs_id":42,"path":"/Vault/d/ab/file","size":5,"mtime":1700000002,"name":"file"}""")

		val item = api.upload("access-token", "/Vault/d/ab/file", "hello".toByteArray(), false)

		assertThat(item.fsId, `is`(42L))
		assertThat(script.urls[0], containsString("method=precreate"))
		assertThat(script.urls[1], containsString("method=upload"))
		assertThat(script.urls[1], containsString("partseq=0"))
		assertThat(script.urls[2], containsString("method=create"))
		assertThat(script.bodies[0], containsString("block_list="))
		assertThat(script.bodies[2], containsString("uploadid=upload-1"))
	}

	@Test
	fun testDownloadUsesFileMetasThenTheDlinkWithTheRequiredUserAgent() {
		script.add(200, """{"errno":0,"list":[{"fs_id":7,"dlink":"https://d.pcs.baidu.com/file/abc","filename":"cipher","size":4}]}""")
		script.add(200, "data")

		val out = ByteArrayOutputStream()
		api.download("access-token", 7, out)

		assertThat(out.toString(StandardCharsets.UTF_8), `is`("data"))
		assertThat(script.urls[0], containsString("method=filemetas"))
		assertThat(script.urls[0], containsString("fsids=%5B7%5D"))
		assertThat(script.urls[1], containsString("https://d.pcs.baidu.com/file/abc"))
		assertThat(script.urls[1], containsString("access_token=access-token"))
		assertThat(script.userAgents[1], `is`(BaiduApi.DLINK_USER_AGENT))
	}

	@Test
	fun testRenameAndDeleteUseTheFileManagerContract() {
		script.add(200, """{"errno":0,"info":[{"errno":0,"path":"/Vault/a"}]}""")
		script.add(200, """{"errno":0,"info":[{"errno":0,"path":"/Vault/a"}]}""")

		api.manage("access-token", "rename", """[{"path":"/Vault/a","newname":"b"}]""")
		api.manage("access-token", "delete", """[{"path":"/Vault/b"}]""")

		assertThat(script.urls[0], containsString("opera=rename"))
		assertThat(script.bodies[0], containsString("newname"))
		assertThat(script.urls[1], containsString("opera=delete"))
		assertThat(script.bodies[1], containsString("filelist="))
	}

	@Test
	fun testOAuthExchangeAndRefreshSendTheAppSecretOnlyInTheBody() {
		script.add(200, """{"access_token":"access","refresh_token":"refresh","expires_in":3600}""")
		script.add(200, """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600}""")

		val exchanged = oauth.exchange("auth-code")
		val refreshed = oauth.refresh(exchanged.refreshToken)

		assertThat(exchanged.accessToken, `is`("access"))
		assertThat(refreshed.refreshToken, `is`("refresh-2"))
		assertThat(script.bodies[0], containsString("grant_type=authorization_code"))
		assertThat(script.bodies[0], containsString("code=auth-code"))
		assertThat(script.bodies[0], containsString("client_id=app-key"))
		assertThat(script.bodies[0], containsString("client_secret=app-secret"))
		assertThat(script.bodies[0], containsString("redirect_uri=cryptomatorfork%3A%2F%2Foauth"))
		assertThat(script.bodies[1], containsString("grant_type=refresh_token"))
		assertThat(script.urls[0], not(containsString("app-secret")))
	}

	@Test
	fun testOAuthWithoutCredentialsFailsBeforeARequest() {
		val unconfigured = BaiduOAuth(http, "", "", BaiduOAuth.REDIRECT_URI)

		assertThrows(java.io.IOException::class.java) { unconfigured.exchange("code") }
		assertThat(script.requestCount, `is`(0))
	}

	@Test
	fun testUserInfoReadsTheAccountId() {
		script.add(200, """{"errno":0,"baidu_name":"ada","netdisk_name":"Ada","uk":99}""")

		val user = api.userInfo("access-token")

		assertThat(user.uk, `is`(99L))
		assertThat(user.baiduName, `is`("ada"))
		assertThat(script.urls.single(), containsString("method=uinfo"))
	}

	private class ScriptedHttp : Interceptor {

		private val pending = ArrayDeque<Pair<Int, String>>()
		val urls = ArrayList<String>()
		val bodies = ArrayList<String>()
		val userAgents = ArrayList<String>()
		var requestCount = 0

		fun add(code: Int, body: String) {
			pending.addLast(code to body)
		}

		override fun intercept(chain: Interceptor.Chain): Response {
			requestCount++
			val request = chain.request()
			urls.add(request.url.toString())
			userAgents.add(request.header("User-Agent") ?: "")
			val buffer = Buffer()
			request.body?.writeTo(buffer)
			bodies.add(buffer.readUtf8())
			val (code, body) = pending.removeFirst()
			return Response.Builder() //
				.request(request) //
				.protocol(Protocol.HTTP_1_1) //
				.code(code) //
				.message("") //
				.body(body.toResponseBody("application/json".toMediaType())) //
				.build()
		}
	}
}
