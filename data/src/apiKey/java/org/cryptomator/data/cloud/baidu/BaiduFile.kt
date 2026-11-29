package org.cryptomator.data.cloud.baidu

import org.cryptomator.domain.Cloud
import org.cryptomator.domain.CloudFile
import java.util.Date

internal class BaiduFile(
	override val parent: BaiduFolder,
	override val name: String,
	override val path: String,
	override val size: Long?,
	override val modified: Date?,
	val fsId: Long?
) : CloudFile, BaiduNode {

	override val isFolder: Boolean = false

	override val cloud: Cloud?
		get() = parent.cloud
}
