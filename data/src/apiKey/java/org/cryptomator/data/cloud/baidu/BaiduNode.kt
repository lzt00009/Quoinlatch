package org.cryptomator.data.cloud.baidu

import org.cryptomator.domain.CloudNode

internal interface BaiduNode : CloudNode {

	val isFolder: Boolean
	override val name: String
	override val path: String
	override val parent: BaiduFolder?
}
