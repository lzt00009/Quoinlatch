package org.cryptomator.data.cloud.baidu

import android.content.Context
import org.cryptomator.data.util.NetworkTimeout
import okhttp3.OkHttpClient

/**
 * Baidu requests are not passed through the debug HTTP logger. Access tokens travel in the query string,
 * and that logger prints URLs.
 */
internal object BaiduHttpClient {

	fun create(): OkHttpClient {
		return OkHttpClient.Builder() //
			.connectTimeout(NetworkTimeout.CONNECTION.timeout, NetworkTimeout.CONNECTION.unit) //
			.readTimeout(NetworkTimeout.READ.timeout, NetworkTimeout.READ.unit) //
			.writeTimeout(NetworkTimeout.WRITE.timeout, NetworkTimeout.WRITE.unit) //
			.build()
	}

	@Suppress("UNUSED_PARAMETER")
	fun create(@Suppress("UNUSED") context: Context): OkHttpClient = create()
}
