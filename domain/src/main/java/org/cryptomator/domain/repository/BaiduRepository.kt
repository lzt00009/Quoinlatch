package org.cryptomator.domain.repository

import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.exception.BackendException

interface BaiduRepository {

	@Throws(BackendException::class)
	fun authenticate(authorizationCode: String): BaiduCloud

	@Throws(BackendException::class)
	fun reauthenticate(cloud: BaiduCloud, authorizationCode: String): BaiduCloud
}
