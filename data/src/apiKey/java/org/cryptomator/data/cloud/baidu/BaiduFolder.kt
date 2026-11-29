package org.cryptomator.data.cloud.baidu

import org.cryptomator.domain.Cloud
import org.cryptomator.domain.CloudFolder

internal open class BaiduFolder(override val parent: BaiduFolder?, override val name: String, override val path: String) : CloudFolder, BaiduNode {

	override val isFolder: Boolean = true

	override val cloud: Cloud?
		get() = parent?.cloud

	override fun withCloud(cloud: Cloud?): BaiduFolder {
		return BaiduFolder(parent?.withCloud(cloud), name, path)
	}
}
