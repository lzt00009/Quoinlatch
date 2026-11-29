/*
 * Unofficial fork of Cryptomator for Android (GPLv3). See LICENSE.txt.
 * Wrapped masterkeys stay in app-private storage. This class never logs them.
 */
package org.cryptomator.util.crypto;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

public final class KeyFileUnlockStore {

	private final File directory;

	public KeyFileUnlockStore(File directory) {
		this.directory = directory;
	}

	public void save(long vaultId, byte[] wrapped) throws IOException {
		if (wrapped == null || wrapped.length == 0) {
			throw new IOException("Refusing to store an empty key wrap");
		}
		if (!directory.isDirectory() && !directory.mkdirs()) {
			throw new IOException("Could not create the key-file unlock directory");
		}
		File target = fileFor(vaultId);
		File temporary = new File(directory, vaultId + ".wrap.tmp");
		try (FileOutputStream out = new FileOutputStream(temporary)) {
			out.write(wrapped);
			out.getFD().sync();
		}
		if (target.exists() && !target.delete()) {
			temporary.delete();
			throw new IOException("Could not replace the existing key wrap");
		}
		if (!temporary.renameTo(target)) {
			temporary.delete();
			throw new IOException("Could not store the key wrap");
		}
	}

	public byte[] load(long vaultId) throws IOException {
		File target = fileFor(vaultId);
		if (!target.isFile()) {
			return null;
		}
		return Files.readAllBytes(target.toPath());
	}

	public boolean exists(long vaultId) {
		return fileFor(vaultId).isFile();
	}

	public void delete(long vaultId) {
		fileFor(vaultId).delete();
	}

	private File fileFor(long vaultId) {
		return new File(directory, vaultId + ".wrap");
	}
}
