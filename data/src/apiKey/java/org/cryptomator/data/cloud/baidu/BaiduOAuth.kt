/*
 * Unofficial fork of Cryptomator for Android (GPLv3). See LICENSE.txt.
 * Baidu open-platform OAuth. The app key and secret are supplied by the caller and are not logged.
 */
package org.cryptomator.data.cloud.baidu

import org.cryptomator.util.BaiduOAuthContract
import java.io.IOException
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

internal class BaiduOAuth @JvmOverloads constructor(
	private val http: OkHttpClient,
	private val appKey: String,
	private val secretKey: String,
	private val redirectUri: String,
	private val tokenUrl: String = TOKEN_URL
) {

	@Throws(IOException::class)
	fun exchange(authorizationCode: String): BaiduTokens {
		return request(
			FormBody.Builder() //
				.add("grant_type", "authorization_code") //
				.add("code", authorizationCode) //
				.add("redirect_uri", redirectUri)
		)
	}

	@Throws(IOException::class)
	fun refresh(refreshToken: String): BaiduTokens {
		return request(
			FormBody.Builder() //
				.add("grant_type", "refresh_token") //
				.add("refresh_token", refreshToken)
		)
	}

	@Throws(IOException::class)
	private fun request(form: FormBody.Builder): BaiduTokens {
		if (appKey.isBlank() || secretKey.isBlank()) {
			throw IOException("Baidu app key and secret are not configured")
		}
		val body = form //
			.add("client_id", appKey) //
			.add("client_secret", secretKey) //
			.build()
		val response = http.newCall(Request.Builder().url(tokenUrl).post(body).build()).execute()
		val payload = response.use { BaiduApi.gson.fromJson(it.body?.string().orEmpty(), BaiduTokenResponse::class.java) }
		if (payload?.accessToken.isNullOrBlank() || payload.refreshToken.isNullOrBlank()) {
			throw IOException("Baidu token request failed")
		}
		return BaiduTokens(payload.accessToken, payload.refreshToken, System.currentTimeMillis() + payload.expiresIn * 1000)
	}

	companion object {

		const val AUTHORIZE_URL = BaiduOAuthContract.AUTHORIZE_URL
		const val TOKEN_URL = "https://openapi.baidu.com/oauth/2.0/token"
		const val REDIRECT_URI = BaiduOAuthContract.REDIRECT_URI
		const val SCOPE = BaiduOAuthContract.SCOPE
	}
}

internal data class BaiduTokenResponse(
	@com.google.gson.annotations.SerializedName("access_token") val accessToken: String? = null,
	@com.google.gson.annotations.SerializedName("refresh_token") val refreshToken: String? = null,
	@com.google.gson.annotations.SerializedName("expires_in") val expiresIn: Long = 0
)
