package org.cryptomator.presentation.model

import org.cryptomator.util.FlavorConfig
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ApkstoreCloudCatalogTest {

	@Test
	fun sideloadBuildKeepsEveryCloudFamily() {
		if (FlavorConfig.isLiteFlavor || FlavorConfig.excludesGoogleDrive) {
			return
		}
		val names = CloudTypeModel.entries.map { it.name }.toSet()
		listOf(
			"DROPBOX",
			"GOOGLE_DRIVE",
			"ONEDRIVE",
			"SHAREPOINT",
			"PCLOUD",
			"BOX",
			"BAIDU",
			"WEBDAV",
			"S3",
			"LOCAL"
		).forEach { assertTrue(names.contains(it), it) }
	}
}
