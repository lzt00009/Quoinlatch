package org.cryptomator.data.cloud.baidu

import android.content.Context
import org.cryptomator.domain.exception.BackendException
import org.cryptomator.domain.exception.CloudNodeAlreadyExistsException
import org.cryptomator.domain.exception.FatalBackendException
import org.cryptomator.domain.exception.ParentFolderIsNullException
import org.cryptomator.domain.usecases.ProgressAware
import org.cryptomator.domain.usecases.cloud.DataSource
import org.cryptomator.domain.usecases.cloud.DownloadState
import org.cryptomator.domain.usecases.cloud.Progress
import org.cryptomator.domain.usecases.cloud.UploadState
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.Date

internal class BaiduImpl(
	private val cloud: org.cryptomator.domain.BaiduCloud,
	private val session: BaiduSession,
	private val idCache: BaiduIdCache,
	private val context: Context
) {

	fun root(): BaiduFolder = RootBaiduFolder(cloud)

	fun resolve(path: String): BaiduFolder {
		val names = path.removePrefix("/").split("/").filter { it.isNotEmpty() }
		var folder = root()
		for (name in names) {
			folder = folder(folder, name)
		}
		return folder
	}

	fun file(parent: BaiduFolder, name: String, size: Long?): BaiduFile {
		return BaiduFile(parent, name, childPath(parent, name), size, null, idCache.get(childPath(parent, name)))
	}

	fun folder(parent: BaiduFolder, name: String): BaiduFolder {
		return BaiduFolder(parent, name, childPath(parent, name))
	}

	@Throws(IOException::class)
	fun exists(node: BaiduNode): Boolean {
		if (node.path.isEmpty()) {
			return true
		}
		return find(node) != null
	}

	@Throws(IOException::class)
	fun metadata(file: BaiduFile): BaiduFile? {
		val item = find(file) ?: return null
		if (item.folder) {
			return null
		}
		idCache.put(file.path, item.fsId)
		return BaiduFile(file.parent, file.name, file.path, item.size, date(item.mtime), item.fsId)
	}

	@Throws(IOException::class)
	fun list(folder: BaiduFolder): List<BaiduNode> {
		val items = ArrayList<BaiduItem>()
		var start = 0
		while (true) {
			val page = session.call { api, token -> api.list(token, baiduDir(folder.path), start) }
			items.addAll(page.list)
			if (page.list.size < BaiduApi.PAGE_SIZE) {
				break
			}
			start += page.list.size
		}
		return items.map { item ->
			idCache.put(item.path.ifEmpty { childPath(folder, item.name) }, item.fsId)
			if (item.folder) {
				folder(folder, item.name.ifEmpty { item.path.substringAfterLast('/') })
			} else {
				BaiduFile(folder, item.name.ifEmpty { item.path.substringAfterLast('/') }, item.path.ifEmpty { childPath(folder, item.name) }, item.size, date(item.mtime), item.fsId)
			}
		}
	}

	@Throws(IOException::class, BackendException::class)
	fun create(folder: BaiduFolder): BaiduFolder {
		if (exists(folder)) {
			throw CloudNodeAlreadyExistsException(folder.name)
		}
		session.call { api, token -> api.createFolder(token, folder.path) }
		return folder
	}

	@Throws(IOException::class, BackendException::class)
	fun move(source: BaiduNode, target: BaiduNode): BaiduNode {
		val targetParent = target.parent ?: throw ParentFolderIsNullException(target.name)
		if (exists(target)) {
			throw CloudNodeAlreadyExistsException(target.name)
		}
		val sameParent = source.parent?.path == targetParent.path
		if (sameParent) {
			val fileList = BaiduApi.gson.toJson(listOf(mapOf("path" to source.path, "newname" to target.name)))
			session.call { api, token -> api.manage(token, "rename", fileList) }
		} else {
			val fileList = BaiduApi.gson.toJson(listOf(mapOf("path" to source.path, "dest" to baiduDir(targetParent.path), "newname" to target.name)))
			session.call { api, token -> api.manage(token, "move", fileList) }
		}
		idCache.remove(source.path)
		return if (target is BaiduFolder) target else target as BaiduFile
	}

	@Throws(IOException::class, BackendException::class)
	fun write(file: BaiduFile, data: DataSource, progressAware: ProgressAware<UploadState>, replace: Boolean, size: Long): BaiduFile {
		if (!replace && exists(file)) {
			throw CloudNodeAlreadyExistsException(file.name)
		}
		progressAware.onProgress(Progress.started(UploadState.upload(file)))
		val bytes = readAll(data)
		val uploaded = session.call { api, token -> api.upload(token, file.path, bytes, replace) }
		bytes.fill(0)
		idCache.put(file.path, uploaded.fsId)
		progressAware.onProgress(Progress.completed(UploadState.upload(uploadedFile(file, uploaded))))
		return uploadedFile(file, uploaded)
	}

	@Throws(IOException::class)
	fun read(file: BaiduFile, data: OutputStream, progressAware: ProgressAware<DownloadState>) {
		val fsId = idCache.get(file.path) ?: find(file)?.fsId ?: throw BaiduApiException(-9, 0)
		idCache.put(file.path, fsId)
		progressAware.onProgress(Progress.started(DownloadState.download(file)))
		session.call { api, token -> api.download(token, fsId, data) }
		progressAware.onProgress(Progress.completed(DownloadState.download(file)))
	}

	@Throws(IOException::class)
	fun delete(node: BaiduNode) {
		val fileList = BaiduApi.gson.toJson(listOf(mapOf("path" to node.path)))
		session.call { api, token -> api.manage(token, "delete", fileList) }
		idCache.remove(node.path)
	}

	@Throws(IOException::class)
	fun currentAccount(): String {
		val user = session.call { api, token -> api.userInfo(token) }
		return user.baiduName ?: user.netdiskName ?: user.uk.toString()
	}

	fun logout() {
		// The repository clears persisted tokens. Nothing to forget in memory beyond the session, which is dropped with the repository.
	}

	@Throws(IOException::class)
	private fun find(node: BaiduNode): BaiduItem? {
		val parent = node.parent ?: return null
		return listItems(parent).firstOrNull { it.name == node.name || it.path == node.path }
	}

	@Throws(IOException::class)
	private fun listItems(folder: BaiduFolder): List<BaiduItem> {
		val items = ArrayList<BaiduItem>()
		var start = 0
		while (true) {
			val page = session.call { api, token -> api.list(token, baiduDir(folder.path), start) }
			items.addAll(page.list)
			if (page.list.size < BaiduApi.PAGE_SIZE) {
				break
			}
			start += page.list.size
		}
		items.forEach { idCache.put(it.path, it.fsId) }
		return items
	}

	@Throws(IOException::class)
	private fun readAll(data: DataSource): ByteArray {
		val temporary = File.createTempFile("baidu-upload", ".bin", context.cacheDir)
		try {
			data.open(context)?.use { input -> temporary.outputStream().use { output -> input.copyTo(output) } } ?: throw FatalBackendException("Upload source is empty")
			return temporary.readBytes()
		} finally {
			temporary.delete()
		}
	}

	private fun uploadedFile(file: BaiduFile, item: BaiduItem): BaiduFile {
		return BaiduFile(file.parent, file.name, file.path, item.size, date(item.mtime), item.fsId)
	}

	private fun childPath(parent: BaiduFolder, name: String): String {
		return if (parent.path.isEmpty()) "/$name" else parent.path.trimEnd('/') + "/" + name
	}

	private fun baiduDir(path: String): String {
		return if (path.isEmpty()) "/" else path
	}

	private fun date(mtimeSeconds: Long): Date? {
		return if (mtimeSeconds <= 0) null else Date(mtimeSeconds * 1000)
	}
}
