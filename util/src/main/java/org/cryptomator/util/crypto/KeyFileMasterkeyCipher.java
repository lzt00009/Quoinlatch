/*
 * Unofficial fork of Cryptomator for Android (GPLv3). See LICENSE.txt.
 * This helper wraps a vault masterkey for an additional on-device unlock.
 * It does not replace the password-encrypted masterkey.cryptomator file.
 */
package org.cryptomator.util.crypto;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-GCM wrap of a raw Cryptomator masterkey (64 bytes: enc key || mac key).
 * The wrapping key is HKDF-SHA256 of a user-held key file. The wrapped blob is stored
 * only on this device; the key file itself is what the user keeps.
 */
public final class KeyFileMasterkeyCipher {

	public static final int MASTERKEY_LEN = 64;
	public static final int KEY_FILE_LEN = 32;
	public static final int MAX_KEY_FILE_LEN = 1024 * 1024;
	static final byte[] MAGIC = new byte[] {'C', 'M', 'K', '1'};
	private static final int SALT_LEN = 16;
	private static final int IV_LEN = 12;
	private static final int HEADER_LEN = MAGIC.length + SALT_LEN + IV_LEN;
	private static final byte[] HKDF_INFO = "cryptomator-fork-keyfile-v1".getBytes(java.nio.charset.StandardCharsets.UTF_8);

	private KeyFileMasterkeyCipher() {
	}

	public static byte[] generateKeyFile(SecureRandom random) {
		byte[] keyFile = new byte[KEY_FILE_LEN];
		random.nextBytes(keyFile);
		return keyFile;
	}

	public static byte[] wrap(byte[] masterkey, byte[] keyFile, SecureRandom random) {
		requireMasterkey(masterkey);
		requireKeyFile(keyFile);
		byte[] salt = new byte[SALT_LEN];
		byte[] iv = new byte[IV_LEN];
		random.nextBytes(salt);
		random.nextBytes(iv);
		byte[] aesKey = hkdfSha256(keyFile, salt, HKDF_INFO, 32);
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new GCMParameterSpec(128, iv));
			byte[] ciphertext = cipher.doFinal(masterkey);
			byte[] wrapped = new byte[HEADER_LEN + ciphertext.length];
			System.arraycopy(MAGIC, 0, wrapped, 0, MAGIC.length);
			System.arraycopy(salt, 0, wrapped, MAGIC.length, SALT_LEN);
			System.arraycopy(iv, 0, wrapped, MAGIC.length + SALT_LEN, IV_LEN);
			System.arraycopy(ciphertext, 0, wrapped, HEADER_LEN, ciphertext.length);
			return wrapped;
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("AES-GCM is required", e);
		} finally {
			Arrays.fill(aesKey, (byte) 0);
			Arrays.fill(salt, (byte) 0);
			Arrays.fill(iv, (byte) 0);
		}
	}

	public static byte[] unwrap(byte[] wrapped, byte[] keyFile) throws KeyFileRejectedException {
		requireKeyFile(keyFile);
		if (wrapped == null || wrapped.length < HEADER_LEN + MASTERKEY_LEN + 16 || !startsWithMagic(wrapped)) {
			throw new KeyFileRejectedException();
		}
		byte[] salt = Arrays.copyOfRange(wrapped, MAGIC.length, MAGIC.length + SALT_LEN);
		byte[] iv = Arrays.copyOfRange(wrapped, MAGIC.length + SALT_LEN, HEADER_LEN);
		byte[] aesKey = hkdfSha256(keyFile, salt, HKDF_INFO, 32);
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new GCMParameterSpec(128, iv));
			byte[] masterkey = cipher.doFinal(wrapped, HEADER_LEN, wrapped.length - HEADER_LEN);
			if (masterkey.length != MASTERKEY_LEN) {
				Arrays.fill(masterkey, (byte) 0);
				throw new KeyFileRejectedException();
			}
			return masterkey;
		} catch (GeneralSecurityException e) {
			throw new KeyFileRejectedException();
		} finally {
			Arrays.fill(aesKey, (byte) 0);
			Arrays.fill(salt, (byte) 0);
			Arrays.fill(iv, (byte) 0);
		}
	}

	private static boolean startsWithMagic(byte[] wrapped) {
		for (int i = 0; i < MAGIC.length; i++) {
			if (wrapped[i] != MAGIC[i]) {
				return false;
			}
		}
		return true;
	}

	private static void requireMasterkey(byte[] masterkey) {
		if (masterkey == null || masterkey.length != MASTERKEY_LEN) {
			throw new IllegalArgumentException("Masterkey must be 64 bytes");
		}
	}

	static void requireKeyFile(byte[] keyFile) {
		if (keyFile == null || keyFile.length == 0 || keyFile.length > MAX_KEY_FILE_LEN) {
			throw new IllegalArgumentException("Key file is empty or larger than 1 MiB");
		}
	}

	/**
	 * HKDF-SHA256 (RFC 5869), extract-and-expand.
	 */
	static byte[] hkdfSha256(byte[] ikm, byte[] salt, byte[] info, int length) {
		try {
			Mac extract = Mac.getInstance("HmacSHA256");
			extract.init(new SecretKeySpec(salt, "HmacSHA256"));
			byte[] prk = extract.doFinal(ikm);
			try {
				Mac expand = Mac.getInstance("HmacSHA256");
				expand.init(new SecretKeySpec(prk, "HmacSHA256"));
				byte[] okm = new byte[length];
				byte[] previous = new byte[0];
				int offset = 0;
				int counter = 1;
				while (offset < length) {
					expand.reset();
					expand.update(previous);
					expand.update(info);
					expand.update((byte) counter);
					previous = expand.doFinal();
					int copy = Math.min(previous.length, length - offset);
					System.arraycopy(previous, 0, okm, offset, copy);
					offset += copy;
					counter++;
				}
				Arrays.fill(previous, (byte) 0);
				return okm;
			} finally {
				Arrays.fill(prk, (byte) 0);
			}
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HmacSHA256 is required", e);
		}
	}
}
