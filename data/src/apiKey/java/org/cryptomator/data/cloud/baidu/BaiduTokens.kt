package org.cryptomator.data.cloud.baidu

import com.google.gson.annotations.SerializedName

internal class BaiduTokens(
	@SerializedName("access_token") val accessToken: String,
	@SerializedName("refresh_token") val refreshToken: String,
	@SerializedName("expires_at") val expiresAt: Long
) {

	fun expiresSoon(): Boolean {
		return System.currentTimeMillis() > expiresAt - EXPIRY_MARGIN_MILLIS
	}

	companion object {

		private const val EXPIRY_MARGIN_MILLIS = 60_000L
	}
}
