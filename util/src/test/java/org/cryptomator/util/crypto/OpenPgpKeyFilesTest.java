package org.cryptomator.util.crypto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class OpenPgpKeyFilesTest {

	private final SecureRandom random = new SecureRandom();

	@Test
	void encryptsTheKeyFileToTheGeneratedKey() throws Exception {
		char[] passphrase = "correct horse".toCharArray();
		OpenPgpKeyFiles.KeyMaterial key = OpenPgpKeyFiles.generate(passphrase, random);
		byte[] payload = "SECRET-MARKER-QUOINLATCH-KEY".getBytes(StandardCharsets.US_ASCII);

		byte[] message = OpenPgpKeyFiles.encrypt(payload, key.publicKeyArmor, random);
		String armor = new String(message, StandardCharsets.US_ASCII);

		assertTrue(OpenPgpKeyFiles.isArmoredMessage(message));
		assertFalse(armor.contains("SECRET-MARKER-QUOINLATCH-KEY"));
		assertFalse(armor.contains("correct horse"));
		assertArrayEquals(payload, OpenPgpKeyFiles.decrypt(message, key.secretKeyArmor, passphrase));
		Arrays.fill(passphrase, '\0');
	}

	@Test
	void wrongPassphraseIsRejectedWithoutEchoingIt() throws Exception {
		char[] passphrase = "right-pass".toCharArray();
		OpenPgpKeyFiles.KeyMaterial key = OpenPgpKeyFiles.generate(passphrase, random);
		byte[] message = OpenPgpKeyFiles.encrypt(new byte[] {1, 2, 3, 4}, key.publicKeyArmor, random);

		OpenPgpRejectedException rejected = assertThrows(OpenPgpRejectedException.class, () -> OpenPgpKeyFiles.decrypt(message, key.secretKeyArmor, "wrong-pass".toCharArray()));

		assertFalse(rejected.getMessage().contains("wrong-pass"));
		assertFalse(rejected.getMessage().contains("right-pass"));
	}

	@Test
	void tamperedMessageIsRejected() throws Exception {
		char[] passphrase = "passphrase".toCharArray();
		OpenPgpKeyFiles.KeyMaterial key = OpenPgpKeyFiles.generate(passphrase, random);
		byte[] message = OpenPgpKeyFiles.encrypt(new byte[] {9, 9, 9, 9}, key.publicKeyArmor, random);
		message[message.length / 2] ^= 0x01;

		assertThrows(OpenPgpRejectedException.class, () -> OpenPgpKeyFiles.decrypt(message, key.secretKeyArmor, passphrase));
	}

	@Test
	void anExportedSecretKeyRoundTrips() throws Exception {
		char[] passphrase = "import-me".toCharArray();
		OpenPgpKeyFiles.KeyMaterial key = OpenPgpKeyFiles.generate(passphrase, random);

		assertTrue(OpenPgpKeyFiles.isSecretKey(key.secretKeyArmor));
		OpenPgpKeyFiles.requireUnlockable(key.secretKeyArmor, passphrase);
		assertThrows(OpenPgpRejectedException.class, () -> OpenPgpKeyFiles.requireUnlockable(key.secretKeyArmor, "nope".toCharArray()));
	}
}
