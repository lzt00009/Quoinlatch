package org.cryptomator.data.repository

import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.exception.FatalBackendException
import org.cryptomator.domain.repository.BaiduRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BaiduRepositoryImpl @Inject constructor() : BaiduRepository {

	override fun authenticate(authorizationCode: String): BaiduCloud {
		throw FatalBackendException("Baidu Netdisk is not supported in the lite flavor")
	}

	override fun reauthenticate(cloud: BaiduCloud, authorizationCode: String): BaiduCloud {
		throw FatalBackendException("Baidu Netdisk is not supported in the lite flavor")
	}
}
