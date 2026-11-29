package org.cryptomator.presentation.model

import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.Cloud
import org.cryptomator.presentation.R

class BaiduCloudModel(cloud: Cloud) : CloudModel(cloud) {

	override fun name(): Int {
		return R.string.cloud_names_baidu
	}

	override fun username(): String? {
		return cloud().username()
	}

	private fun cloud(): BaiduCloud {
		return toCloud() as BaiduCloud
	}

	override fun cloudType(): CloudTypeModel {
		return CloudTypeModel.BAIDU
	}
}
