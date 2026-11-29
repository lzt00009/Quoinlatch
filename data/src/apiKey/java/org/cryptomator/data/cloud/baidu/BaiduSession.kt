package org.cryptomator.data.cloud.baidu

import org.cryptomator.domain.BaiduCloud
import java.io.IOException

/**
 * Runs one xpan call and, on an authentication error, refreshes the token once and retries.
 * Refreshed tokens are stored before the retry. Nothing about the token is logged.
 */
internal class BaiduSession(
	private val cloud: BaiduCloud,
	private val api: BaiduApi,
	private val tokenStore: BaiduTokenStore,
	private val oAuth: BaiduOAuth
) {

	private var tokens: BaiduTokens? = null

	@Throws(IOException::class)
	fun <T> call(block: (BaiduApi, String) -> T): T {
		val used = validTokens()
		return try {
			block(api, used.accessToken)
		} catch (e: BaiduApiException) {
			if (!e.isAuthenticationError) {
				throw e
			}
			block(api, refresh(used).accessToken)
		}
	}

	@Synchronized
	private fun validTokens(): BaiduTokens {
		val current = tokens ?: tokenStore.load(cloud)
		return (if (current.expiresSoon()) tokenStore.refresh(cloud, current, oAuth) else current).also { tokens = it }
	}

	@Synchronized
	private fun refresh(rejected: BaiduTokens): BaiduTokens {
		return tokenStore.refresh(cloud, rejected, oAuth).also { tokens = it }
	}
}
