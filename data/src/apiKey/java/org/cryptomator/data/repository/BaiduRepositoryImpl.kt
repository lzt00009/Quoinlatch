package org.cryptomator.data.repository

import android.content.Context
import org.cryptomator.data.BuildConfig
import org.cryptomator.data.cloud.baidu.BaiduApi
import org.cryptomator.data.cloud.baidu.BaiduHttpClient
import org.cryptomator.data.cloud.baidu.BaiduOAuth
import org.cryptomator.data.cloud.baidu.BaiduTokenStore
import org.cryptomator.data.cloud.baidu.BaiduTokens
import org.cryptomator.data.cloud.baidu.BaiduUser
import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.CloudType
import org.cryptomator.domain.exception.BackendException
import org.cryptomator.domain.exception.FatalBackendException
import org.cryptomator.domain.exception.NetworkConnectionException
import org.cryptomator.domain.exception.authentication.WrongCredentialsException
import org.cryptomator.domain.repository.BaiduRepository
import org.cryptomator.domain.repository.CloudRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BaiduRepositoryImpl @Inject constructor(
	private val context: Context,
	private val cloudRepository: CloudRepository,
	private val tokenStore: BaiduTokenStore
) : BaiduRepository {

	@Throws(BackendException::class)
	override fun authenticate(authorizationCode: String): BaiduCloud {
		val (tokens, user) = signIn(authorizationCode)
		val userId = requireUserId(user)
		val existing = cloudRepository.clouds(CloudType.BAIDU).map { it as BaiduCloud }.firstOrNull { it.userId() == userId }
		return store(existing ?: BaiduCloud.aBaiduCloud().withUserId(userId).build(), user, tokens)
	}

	@Throws(BackendException::class)
	override fun reauthenticate(cloud: BaiduCloud, authorizationCode: String): BaiduCloud {
		val (tokens, user) = signIn(authorizationCode)
		if (requireUserId(user) != cloud.userId()) {
			throw WrongCredentialsException(cloud)
		}
		return store(cloud, user, tokens)
	}

	private fun signIn(authorizationCode: String): Pair<BaiduTokens, BaiduUser> {
		if (BuildConfig.BAIDU_APP_KEY.isBlank() || BuildConfig.BAIDU_SECRET_KEY.isBlank()) {
			throw FatalBackendException("Baidu app key and secret are not configured")
		}
		val http = BaiduHttpClient.create(context)
		return try {
			val tokens = BaiduOAuth(http, BuildConfig.BAIDU_APP_KEY, BuildConfig.BAIDU_SECRET_KEY, BaiduOAuth.REDIRECT_URI).exchange(authorizationCode)
			tokens to BaiduApi(http).userInfo(tokens.accessToken)
		} catch (e: IOException) {
			throw NetworkConnectionException(e)
		}
	}

	private fun requireUserId(user: BaiduUser): String {
		if (user.uk == 0L) {
			throw FatalBackendException("Baidu account has no id")
		}
		return user.uk.toString()
	}

	private fun store(cloud: BaiduCloud, user: BaiduUser, tokens: BaiduTokens): BaiduCloud {
		val stored = cloudRepository.store(
			BaiduCloud.aCopyOf(cloud) //
				.withUsername(user.baiduName ?: user.netdiskName ?: user.uk.toString()) //
				.build()
		) as BaiduCloud
		tokenStore.store(stored, tokens)
		return stored
	}
}
