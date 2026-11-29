package org.cryptomator.data.cloud.baidu

import java.util.concurrent.ConcurrentHashMap

internal class BaiduIdCache {

	private val ids = ConcurrentHashMap<String, Long>()

	fun put(path: String, fsId: Long) {
		if (fsId != 0L) {
			ids[path] = fsId
		}
	}

	fun get(path: String): Long? = ids[path]

	fun remove(path: String) {
		ids.remove(path)
	}
}
