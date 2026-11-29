package org.cryptomator.presentation.util

import android.content.Context
import android.net.Uri
import java.io.IOException

/**
 * Reads and writes a key file the user picked. The bytes are a secret; this helper does not log them.
 */
object KeyFileDocuments {

	const val MAX_BYTES = 1024 * 1024

	@Throws(IOException::class)
	fun read(context: Context, uri: Uri): ByteArray {
		val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IOException("Could not read the key file")
		if (bytes.isEmpty() || bytes.size > MAX_BYTES) {
			bytes.fill(0)
			throw IOException("Key file is empty or larger than 1 MiB")
		}
		return bytes
	}

	@Throws(IOException::class)
	fun write(context: Context, uri: Uri, bytes: ByteArray) {
		context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IOException("Could not write the key file")
	}
}
