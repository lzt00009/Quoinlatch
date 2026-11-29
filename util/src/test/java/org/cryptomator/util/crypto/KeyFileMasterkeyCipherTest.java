package org.cryptomator.util.crypto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KeyFileMasterkeyCipherTest {

	private final SecureRandom random = new SecureRandom();

	@Test
	void wrapsAndUnwrapsTheMasterkey() throws Exception {
		byte[] masterkey = masterkey();
		byte[] keyFile = KeyFileMasterkeyCipher.generateKeyFile(random);

		byte[] wrapped = KeyFileMasterkeyCipher.wrap(masterkey, keyFile, random);
		byte[] unwrapped = KeyFileMasterkeyCipher.unwrap(wrapped, keyFile);

		assertArrayEquals(masterkey, unwrapped);
		assertFalse(contains(wrapped, masterkey));
	}

	@Test
	void twoWrapsOfTheSameKeyDiffer() {
		byte[] masterkey = masterkey();
		byte[] keyFile = KeyFileMasterkeyCipher.generateKeyFile(random);

		byte[] first = KeyFileMasterkeyCipher.wrap(masterkey, keyFile, random);
		byte[] second = KeyFileMasterkeyCipher.wrap(masterkey, keyFile, random);

		assertNotEquals(Arrays.toString(first), Arrays.toString(second));
	}

	@Test
	void wrongKeyFileIsRejectedWithoutEchoingTheKey() {
		byte[] wrapped = KeyFileMasterkeyCipher.wrap(masterkey(), KeyFileMasterkeyCipher.generateKeyFile(random), random);

		KeyFileRejectedException rejected = assertThrows(KeyFileRejectedException.class, () -> KeyFileMasterkeyCipher.unwrap(wrapped, "other-key-file".getBytes(StandardCharsets.UTF_8)));

		assertFalse(rejected.getMessage().contains("other-key-file"));
	}

	@Test
	void tamperedCiphertextIsRejected() {
		byte[] keyFile = KeyFileMasterkeyCipher.generateKeyFile(random);
		byte[] wrapped = KeyFileMasterkeyCipher.wrap(masterkey(), keyFile, random);
		wrapped[wrapped.length - 1] ^= 0x01;

		assertThrows(KeyFileRejectedException.class, () -> KeyFileMasterkeyCipher.unwrap(wrapped, keyFile));
	}

	@Test
	void emptyKeyFileIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> KeyFileMasterkeyCipher.wrap(masterkey(), new byte[0], random));
	}

	@Test
	void aUserSuppliedKeyFileAlsoRoundTrips() throws Exception {
		byte[] keyFile = "not-a-password-but-a-file".getBytes(StandardCharsets.UTF_8);
		byte[] masterkey = masterkey();

		byte[] unwrapped = KeyFileMasterkeyCipher.unwrap(KeyFileMasterkeyCipher.wrap(masterkey, keyFile, random), keyFile);

		assertArrayEquals(masterkey, unwrapped);
	}

	@Test
	void storeKeepsTheWrapOnDiskAndCanDeleteIt(@TempDir java.nio.file.Path dir) throws Exception {
		KeyFileUnlockStore store = new KeyFileUnlockStore(dir.toFile());
		byte[] wrapped = KeyFileMasterkeyCipher.wrap(masterkey(), KeyFileMasterkeyCipher.generateKeyFile(random), random);

		assertNull(store.load(7L));
		store.save(7L, wrapped);

		assertTrue(store.exists(7L));
		assertArrayEquals(wrapped, store.load(7L));
		assertTrue(Files.exists(dir.resolve("7.wrap")));
		store.delete(7L);
		assertFalse(store.exists(7L));
	}

	private static byte[] masterkey() {
		byte[] masterkey = new byte[KeyFileMasterkeyCipher.MASTERKEY_LEN];
		for (int i = 0; i < masterkey.length; i++) {
			masterkey[i] = (byte) (i + 1);
		}
		return masterkey;
	}

	private static boolean contains(byte[] haystack, byte[] needle) {
		if (needle.length == 0 || haystack.length < needle.length) {
			return false;
		}
		for (int i = 0; i <= haystack.length - needle.length; i++) {
			boolean match = true;
			for (int j = 0; j < needle.length; j++) {
				if (haystack[i + j] != needle[j]) {
					match = false;
					break;
				}
			}
			if (match) {
				return true;
			}
		}
		return false;
	}
}
