/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * GPLv3. See LICENSE.txt. The secret key stays in app-private storage and is not logged.
 */
package org.cryptomator.util.crypto;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

public final class OpenPgpKeyRingStore {

	private final File directory;

	public OpenPgpKeyRingStore(File directory) {
		this.directory = directory;
	}

	public boolean exists() {
		return secretFile().isFile() && publicFile().isFile();
	}

	public void save(OpenPgpKeyFiles.KeyMaterial material) throws IOException {
		write(secretFile(), material.secretKeyArmor);
		write(publicFile(), material.publicKeyArmor);
	}

	public byte[] secretKey() throws IOException {
		if (!secretFile().isFile()) {
			return null;
		}
		return Files.readAllBytes(secretFile().toPath());
	}

	public byte[] publicKey() throws IOException {
		if (!publicFile().isFile()) {
			return null;
		}
		return Files.readAllBytes(publicFile().toPath());
	}

	private void write(File target, byte[] bytes) throws IOException {
		if (!directory.isDirectory() && !directory.mkdirs()) {
			throw new IOException("Could not create the OpenPGP directory");
		}
		File temporary = new File(directory, target.getName() + ".tmp");
		try (FileOutputStream out = new FileOutputStream(temporary)) {
			out.write(bytes);
			out.getFD().sync();
		}
		if (target.exists() && !target.delete()) {
			temporary.delete();
			throw new IOException("Could not replace the OpenPGP key");
		}
		if (!temporary.renameTo(target)) {
			temporary.delete();
			throw new IOException("Could not store the OpenPGP key");
		}
	}

	private File secretFile() {
		return new File(directory, "secret.asc");
	}

	private File publicFile() {
		return new File(directory, "public.asc");
	}
}
