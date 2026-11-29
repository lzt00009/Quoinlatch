/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * This file is part of Quoinlatch, an unofficial GPLv3 fork.
 * See LICENSE.txt and NOTICE.
 *
 * Optional OpenPGP layer. It does not replace the password-encrypted masterkey file.
 */
package org.cryptomator.common.keyfile;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;

/**
 * Stores an AES wrap of the raw masterkey on this computer, and returns an OpenPGP message
 * of the 32-byte secret that opens that wrap. The password-encrypted masterkey file is untouched.
 */
@Singleton
public final class KeyFileVaultService {

	private final SecureRandom random;

	@Inject
	public KeyFileVaultService(SecureRandom random) {
		this.random = random;
	}

	public Path configDir() {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		Path home = Path.of(System.getProperty("user.home"));
		if (os.contains("win")) {
			return home.resolve("AppData").resolve("Roaming").resolve("Quoinlatch");
		}
		if (os.contains("mac")) {
			return home.resolve("Library").resolve("Application Support").resolve("Quoinlatch");
		}
		return home.resolve(".config").resolve("Quoinlatch");
	}

	public byte[] create(String vaultId, byte[] rawMasterkey, char[] passphrase) throws IOException, OpenPgpRejectedException {
		byte[] secret = KeyFileMasterkeyCipher.generateKeyFile(random);
		try {
			byte[] publicArmor = loadOrCreateKey(passphrase);
			byte[] wrap = KeyFileMasterkeyCipher.wrap(rawMasterkey, secret, random);
			writeAtomic(wrapPath(vaultId), wrap);
			return OpenPgpKeyFiles.encrypt(secret, publicArmor, random);
		} finally {
			Arrays.fill(secret, (byte) 0);
		}
	}

	public void delete(String vaultId) throws IOException {
		Files.deleteIfExists(wrapPath(vaultId));
	}

	public byte[] unlock(String vaultId, byte[] keyFile, char[] passphrase) throws IOException, OpenPgpRejectedException, KeyFileRejectedException {
		byte[] secret;
		if (OpenPgpKeyFiles.isArmoredMessage(keyFile)) {
			secret = OpenPgpKeyFiles.decrypt(keyFile, Files.readAllBytes(secretPath()), passphrase);
		} else {
			secret = Arrays.copyOf(keyFile, keyFile.length);
		}
		try {
			return KeyFileMasterkeyCipher.unwrap(Files.readAllBytes(wrapPath(vaultId)), secret);
		} finally {
			Arrays.fill(secret, (byte) 0);
		}
	}

	private byte[] loadOrCreateKey(char[] passphrase) throws IOException, OpenPgpRejectedException {
		if (Files.isRegularFile(secretPath())) {
			byte[] secretArmor = Files.readAllBytes(secretPath());
			OpenPgpKeyFiles.requireUnlockable(secretArmor, passphrase);
			if (Files.isRegularFile(publicPath())) {
				return Files.readAllBytes(publicPath());
			}
			byte[] derived = OpenPgpKeyFiles.publicKeyFromSecret(secretArmor);
			writeAtomic(publicPath(), derived);
			return derived;
		}
		OpenPgpKeyFiles.KeyMaterial material = OpenPgpKeyFiles.generate(passphrase, random);
		writeAtomic(secretPath(), material.secretKeyArmor);
		writeAtomic(publicPath(), material.publicKeyArmor);
		return material.publicKeyArmor;
	}

	private Path wrapPath(String vaultId) {
		return configDir().resolve("keyfile-unlock").resolve(sanitize(vaultId) + ".wrap");
	}

	private Path secretPath() {
		return configDir().resolve("openpgp").resolve("secret.asc");
	}

	private Path publicPath() {
		return configDir().resolve("openpgp").resolve("public.asc");
	}

	private static String sanitize(String vaultId) {
		if (vaultId == null || vaultId.isBlank()) {
			return "vault";
		}
		return vaultId.replaceAll("[^A-Za-z0-9._-]", "_");
	}

	private static void writeAtomic(Path path, byte[] bytes) throws IOException {
		Files.createDirectories(path.getParent());
		Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
		Files.write(tmp, bytes);
		try {
			Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
