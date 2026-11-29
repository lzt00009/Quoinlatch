package org.cryptomator.data.cloud.baidu

import android.content.Context
import org.cryptomator.data.cloud.InterceptingCloudContentRepository
import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.exception.BackendException
import org.cryptomator.domain.exception.CloudNodeAlreadyExistsException
import org.cryptomator.domain.exception.FatalBackendException
import org.cryptomator.domain.exception.NetworkConnectionException
import org.cryptomator.domain.exception.NoSuchCloudFileException
import org.cryptomator.domain.exception.authentication.WrongCredentialsException
import org.cryptomator.domain.repository.CloudContentRepository
import org.cryptomator.domain.usecases.ProgressAware
import org.cryptomator.domain.usecases.cloud.DataSource
import org.cryptomator.domain.usecases.cloud.DownloadState
import org.cryptomator.domain.usecases.cloud.UploadState
import org.cryptomator.util.ExceptionUtil
import java.io.IOException
import java.io.OutputStream

internal class BaiduCloudContentRepository(private val cloud: BaiduCloud, session: BaiduSession, tokenStore: BaiduTokenStore, context: Context) :
	InterceptingCloudContentRepository<BaiduCloud, BaiduNode, BaiduFolder, BaiduFile>(Intercepted(cloud, session, tokenStore, context)) {

	@Throws(BackendException::class)
	override fun throwWrappedIfRequired(e: Exception) {
		val apiException = ExceptionUtil.extract(e, BaiduApiException::class.java)
		if (apiException.isPresent) {
			when {
				apiException.get().isAuthenticationError -> throw WrongCredentialsException(cloud)
				apiException.get().isNotFound -> throw NoSuchCloudFileException()
			}
		}
		if (ExceptionUtil.contains(e, IOException::class.java)) {
			throw NetworkConnectionException(e)
		}
	}

	private class Intercepted(cloud: BaiduCloud, session: BaiduSession, private val tokenStore: BaiduTokenStore, context: Context) :
		CloudContentRepository<BaiduCloud, BaiduNode, BaiduFolder, BaiduFile> {

		private val impl = BaiduImpl(cloud, session, BaiduIdCache(), context)

		override fun root(cloud: BaiduCloud): BaiduFolder = impl.root()

		override fun resolve(cloud: BaiduCloud, path: String): BaiduFolder = impl.resolve(path)

		override fun file(parent: BaiduFolder, name: String): BaiduFile = impl.file(parent, name, null)

		override fun file(parent: BaiduFolder, name: String, size: Long?): BaiduFile = impl.file(parent, name, size)

		@Throws(BackendException::class)
		override fun folder(parent: BaiduFolder, name: String): BaiduFolder = impl.folder(parent, name)

		@Throws(BackendException::class)
		override fun exists(node: BaiduNode): Boolean = call { impl.exists(node) }

		@Throws(BackendException::class)
		override fun metadata(file: BaiduFile): BaiduFile? = call { impl.metadata(file) }

		@Throws(BackendException::class)
		override fun list(folder: BaiduFolder): List<BaiduNode> = call { impl.list(folder) }

		@Throws(BackendException::class)
		override fun create(folder: BaiduFolder): BaiduFolder = call { impl.create(folder) }

		@Throws(BackendException::class)
		override fun move(source: BaiduFolder, target: BaiduFolder): BaiduFolder = call { impl.move(source, target) as BaiduFolder }

		@Throws(BackendException::class)
		override fun move(source: BaiduFile, target: BaiduFile): BaiduFile = call { impl.move(source, target) as BaiduFile }

		@Throws(BackendException::class)
		override fun write(file: BaiduFile, data: DataSource, progressAware: ProgressAware<UploadState>, replace: Boolean, size: Long): BaiduFile {
			return call { impl.write(file, data, progressAware, replace, size) }
		}

		@Throws(BackendException::class)
		override fun read(file: BaiduFile, data: OutputStream, progressAware: ProgressAware<DownloadState>) {
			call { impl.read(file, data, progressAware) }
		}

		@Throws(BackendException::class)
		override fun delete(node: BaiduNode) {
			call { impl.delete(node) }
		}

		@Throws(BackendException::class)
		override fun checkAuthenticationAndRetrieveCurrentAccount(cloud: BaiduCloud): String = call { impl.currentAccount() }

		override fun logout(cloud: BaiduCloud) {
			tokenStore.clear(cloud)
		}

		@Throws(BackendException::class)
		private fun <T> call(action: () -> T): T {
			return try {
				action()
			} catch (e: CloudNodeAlreadyExistsException) {
				throw e
			} catch (e: BaiduApiException) {
				if (e.isConflict) {
					throw CloudNodeAlreadyExistsException(e.message)
				}
				throw e
			} catch (e: IOException) {
				throw FatalBackendException(e)
			}
		}
	}
}
