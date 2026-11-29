/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * GPLv3. See LICENSE.txt.
 */
package org.cryptomator.common.keyfile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyFileVaultServiceTest {

	@Test
	void openPgpRoundTripAndRejection(@TempDir Path home) throws Exception {
		String previous = System.setProperty("user.home", home.toString());
		try {
			KeyFileVaultService service = new KeyFileVaultService(new SecureRandom());
			byte[] masterkey = new byte[64];
			new SecureRandom().nextBytes(masterkey);
			char[] passphrase = "test-passphrase".toCharArray();
			byte[] armored = service.create("vault-1", masterkey, passphrase);
			assertTrue(OpenPgpKeyFiles.isArmoredMessage(armored));

			byte[] unlocked = service.unlock("vault-1", armored, passphrase);
			assertArrayEquals(masterkey, unlocked);
			Arrays.fill(unlocked, (byte) 0);

			assertThrows(OpenPgpRejectedException.class, () -> service.unlock("vault-1", armored, "wrong".toCharArray()));
			service.delete("vault-1");
			assertThrows(Exception.class, () -> service.unlock("vault-1", armored, passphrase));
			Arrays.fill(masterkey, (byte) 0);
			Arrays.fill(passphrase, '\0');
		} finally {
			if (previous == null) {
				System.clearProperty("user.home");
			} else {
				System.setProperty("user.home", previous);
			}
		}
	}

	@Test
	void emptyPassphraseIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> OpenPgpKeyFiles.generate(new char[0], new SecureRandom()));
	}

	@Test
	void cipherRejectsTamperedWrap() throws Exception {
		SecureRandom random = new SecureRandom();
		byte[] masterkey = new byte[64];
		byte[] secret = KeyFileMasterkeyCipher.generateKeyFile(random);
		random.nextBytes(masterkey);
		byte[] wrap = KeyFileMasterkeyCipher.wrap(masterkey, secret, random);
		wrap[wrap.length - 1] ^= 0x01;
		assertThrows(KeyFileRejectedException.class, () -> KeyFileMasterkeyCipher.unwrap(wrap, secret));
		assertFalse(Arrays.equals(masterkey, new byte[64]));
	}
}
