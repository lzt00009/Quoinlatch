package org.cryptomator.data.cloud.baidu

import org.cryptomator.domain.BaiduCloud
import org.cryptomator.domain.Cloud

internal class RootBaiduFolder(override val cloud: BaiduCloud) : BaiduFolder(null, "", "") {

	override fun withCloud(cloud: Cloud?): RootBaiduFolder {
		return RootBaiduFolder(cloud as BaiduCloud)
	}
}
