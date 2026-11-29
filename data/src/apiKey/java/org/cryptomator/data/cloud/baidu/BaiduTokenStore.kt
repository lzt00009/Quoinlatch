package org.cryptomator.data.cloud.baidu

import android.content.Context
import org.cryptomator.data.db.dao.CloudDao
import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.exception.authentication.NoAuthenticationProvidedException
import org.cryptomator.util.crypto.CredentialCryptor
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Baidu tokens live only in the local database, encrypted with the same on-device credential cryptor as other clouds.
 */
@Singleton
class BaiduTokenStore @Inject constructor(private val context: Context, private val cloudDao: CloudDao) {

	private val locks = ConcurrentHashMap<Long, Any>()

	internal fun load(cloud: BaiduCloud): BaiduTokens {
		val encrypted = cloud.id()?.let { cloudDao.load(it)?.accessToken } ?: throw NoAuthenticationProvidedException(cloud)
		return BaiduApi.gson.fromJson(CredentialCryptor.getInstance(context).decrypt(encrypted), BaiduTokens::class.java)
	}

	internal fun store(cloud: BaiduCloud, tokens: BaiduTokens) {
		val id = cloud.id() ?: throw IllegalArgumentException("Tokens can only be stored for a saved cloud")
		cloudDao.updateAccessToken(id, CredentialCryptor.getInstance(context).encrypt(BaiduApi.gson.toJson(tokens)))
	}

	internal fun clear(cloud: BaiduCloud) {
		cloud.id()?.let { cloudDao.updateAccessToken(it, null) }
	}

	@Throws(IOException::class)
	internal fun refresh(cloud: BaiduCloud, rejected: BaiduTokens, oAuth: BaiduOAuth): BaiduTokens {
		val id = cloud.id() ?: throw NoAuthenticationProvidedException(cloud)
		synchronized(locks.getOrPut(id) { Any() }) {
			val current = load(cloud)
			if (current.accessToken != rejected.accessToken) {
				return current
			}
			return oAuth.refresh(current.refreshToken).also { store(cloud, it) }
		}
	}
}
