/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * This file is part of Quoinlatch, an unofficial GPLv3 fork.
 * See the repository LICENSE.txt and NOTICE.
 *
 * Optional OpenPGP layer. It does not replace the vault password or masterkey file.
 */
package org.cryptomator.common.keyfile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Arrays;
import java.util.Date;
import java.util.Iterator;
import org.bouncycastle.bcpg.ArmoredOutputStream;
import org.bouncycastle.bcpg.HashAlgorithmTags;
import org.bouncycastle.bcpg.PublicKeyAlgorithmTags;
import org.bouncycastle.bcpg.SymmetricKeyAlgorithmTags;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.openpgp.PGPCompressedData;
import org.bouncycastle.openpgp.PGPEncryptedDataList;
import org.bouncycastle.openpgp.PGPException;
import org.bouncycastle.openpgp.PGPKeyPair;
import org.bouncycastle.openpgp.PGPKeyRingGenerator;
import org.bouncycastle.openpgp.PGPLiteralData;
import org.bouncycastle.openpgp.PGPObjectFactory;
import org.bouncycastle.openpgp.PGPPrivateKey;
import org.bouncycastle.openpgp.PGPPublicKey;
import org.bouncycastle.openpgp.PGPPublicKeyEncryptedData;
import org.bouncycastle.openpgp.PGPPublicKeyRing;
import org.bouncycastle.openpgp.PGPSecretKey;
import org.bouncycastle.openpgp.PGPSecretKeyRing;
import org.bouncycastle.openpgp.PGPSignature;
import org.bouncycastle.openpgp.PGPUtil;
import org.bouncycastle.openpgp.operator.jcajce.JcaKeyFingerprintCalculator;
import org.bouncycastle.openpgp.operator.jcajce.JcaPGPContentSignerBuilder;
import org.bouncycastle.openpgp.operator.jcajce.JcaPGPDigestCalculatorProviderBuilder;
import org.bouncycastle.openpgp.operator.jcajce.JcaPGPKeyPair;
import org.bouncycastle.openpgp.operator.jcajce.JcePBESecretKeyDecryptorBuilder;
import org.bouncycastle.openpgp.operator.jcajce.JcePBESecretKeyEncryptorBuilder;
import org.bouncycastle.openpgp.operator.jcajce.JcePGPDataEncryptorBuilder;
import org.bouncycastle.openpgp.operator.jcajce.JcePublicKeyDataDecryptorFactoryBuilder;
import org.bouncycastle.openpgp.operator.jcajce.JcePublicKeyKeyEncryptionMethodGenerator;
import org.bouncycastle.openpgp.PGPCompressedDataGenerator;
import org.bouncycastle.openpgp.PGPEncryptedDataGenerator;
import org.bouncycastle.openpgp.PGPLiteralDataGenerator;

/**
 * Generates a passphrase-protected OpenPGP key and encrypts a small key-file payload to it.
 * Exceptions never include passphrases, secret keys, or plaintext.
 */
public final class OpenPgpKeyFiles {

	public static final String USER_ID = "Quoinlatch key";
	private static final String PROVIDER = "BC";

	private OpenPgpKeyFiles() {
	}

	public static final class KeyMaterial {

		public final byte[] secretKeyArmor;
		public final byte[] publicKeyArmor;

		public KeyMaterial(byte[] secretKeyArmor, byte[] publicKeyArmor) {
			this.secretKeyArmor = secretKeyArmor;
			this.publicKeyArmor = publicKeyArmor;
		}
	}

	public static KeyMaterial generate(char[] passphrase, SecureRandom random) {
		requirePassphrase(passphrase);
		ensureProvider();
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA", PROVIDER);
			generator.initialize(3072, random);
			KeyPair pair = generator.generateKeyPair();
			PGPKeyPair keyPair = new JcaPGPKeyPair(PublicKeyAlgorithmTags.RSA_GENERAL, pair, new Date());
			PGPKeyRingGenerator ringGenerator = new PGPKeyRingGenerator(
					PGPSignature.POSITIVE_CERTIFICATION,
					keyPair,
					USER_ID,
					new JcaPGPDigestCalculatorProviderBuilder().build().get(HashAlgorithmTags.SHA1),
					null,
					null,
					new JcaPGPContentSignerBuilder(PublicKeyAlgorithmTags.RSA_GENERAL, HashAlgorithmTags.SHA256).setProvider(PROVIDER),
					new JcePBESecretKeyEncryptorBuilder(SymmetricKeyAlgorithmTags.AES_256, new JcaPGPDigestCalculatorProviderBuilder().build().get(HashAlgorithmTags.SHA256)).setProvider(PROVIDER).build(passphrase)
			);
			PGPSecretKeyRing secretRing = ringGenerator.generateSecretKeyRing();
			return new KeyMaterial(armorSecret(secretRing), armorPublic(secretRing.getPublicKey()));
		} catch (Exception e) {
			throw new IllegalStateException("OpenPGP key generation failed");
		}
	}

	public static void requireUnlockable(byte[] secretKeyArmor, char[] passphrase) throws OpenPgpRejectedException {
		extractPrivateKey(secretKeyArmor, passphrase, 0L);
	}

	public static byte[] publicKeyFromSecret(byte[] secretKeyArmor) throws OpenPgpRejectedException {
		ensureProvider();
		try {
			InputStream decoded = PGPUtil.getDecoderStream(new ByteArrayInputStream(secretKeyArmor));
			PGPSecretKeyRing ring = new PGPSecretKeyRing(decoded, new JcaKeyFingerprintCalculator());
			return armorPublic(ring.getPublicKey());
		} catch (Exception e) {
			throw new OpenPgpRejectedException();
		}
	}

	public static byte[] encrypt(byte[] plaintext, byte[] publicKeyArmor, SecureRandom random) {
		if (plaintext == null || plaintext.length == 0) {
			throw new IllegalArgumentException("Nothing to encrypt");
		}
		ensureProvider();
		try {
			PGPPublicKey publicKey = readPublicKey(publicKeyArmor);
			ByteArrayOutputStream armored = new ByteArrayOutputStream();
			try (ArmoredOutputStream armor = new ArmoredOutputStream(armored)) {
				PGPEncryptedDataGenerator encrypted = new PGPEncryptedDataGenerator(
						new JcePGPDataEncryptorBuilder(SymmetricKeyAlgorithmTags.AES_256).setWithIntegrityPacket(true).setSecureRandom(random).setProvider(PROVIDER)
				);
				encrypted.addMethod(new JcePublicKeyKeyEncryptionMethodGenerator(publicKey).setProvider(PROVIDER));
				try (OutputStream encryptedOut = encrypted.open(armor, new byte[4096]);
						OutputStream compressed = new PGPCompressedDataGenerator(PGPCompressedData.ZIP).open(encryptedOut);
						OutputStream literal = new PGPLiteralDataGenerator().open(compressed, PGPLiteralData.BINARY, "key", plaintext.length, new Date())) {
					literal.write(plaintext);
				}
			}
			return armored.toByteArray();
		} catch (Exception e) {
			throw new IllegalStateException("OpenPGP encryption failed");
		}
	}

	public static byte[] decrypt(byte[] armoredMessage, byte[] secretKeyArmor, char[] passphrase) throws OpenPgpRejectedException {
		ensureProvider();
		try {
			InputStream decoded = PGPUtil.getDecoderStream(new ByteArrayInputStream(armoredMessage));
			PGPObjectFactory factory = new org.bouncycastle.openpgp.jcajce.JcaPGPObjectFactory(decoded);
			Object object = factory.nextObject();
			if (!(object instanceof PGPEncryptedDataList)) {
				object = factory.nextObject();
			}
			if (!(object instanceof PGPEncryptedDataList)) {
				throw new OpenPgpRejectedException();
			}
			PGPPublicKeyEncryptedData encrypted = null;
			Iterator<?> it = ((PGPEncryptedDataList) object).getEncryptedDataObjects();
			while (it.hasNext()) {
				Object next = it.next();
				if (next instanceof PGPPublicKeyEncryptedData) {
					encrypted = (PGPPublicKeyEncryptedData) next;
					break;
				}
			}
			if (encrypted == null) {
				throw new OpenPgpRejectedException();
			}
			PGPPrivateKey privateKey = extractPrivateKey(secretKeyArmor, passphrase, encrypted.getKeyID());
			InputStream clear = encrypted.getDataStream(new JcePublicKeyDataDecryptorFactoryBuilder().setProvider(PROVIDER).build(privateKey));
			PGPObjectFactory plain = new org.bouncycastle.openpgp.jcajce.JcaPGPObjectFactory(clear);
			Object message = plain.nextObject();
			if (message instanceof PGPCompressedData) {
				message = new org.bouncycastle.openpgp.jcajce.JcaPGPObjectFactory(((PGPCompressedData) message).getDataStream()).nextObject();
			}
			if (!(message instanceof PGPLiteralData)) {
				throw new OpenPgpRejectedException();
			}
			byte[] payload = ((PGPLiteralData) message).getInputStream().readAllBytes();
			if (encrypted.isIntegrityProtected() && !encrypted.verify()) {
				Arrays.fill(payload, (byte) 0);
				throw new OpenPgpRejectedException();
			}
			return payload;
		} catch (OpenPgpRejectedException e) {
			throw e;
		} catch (Exception e) {
			throw new OpenPgpRejectedException();
		}
	}

	public static boolean isArmoredMessage(byte[] bytes) {
		if (bytes == null || bytes.length < 20) {
			return false;
		}
		String head = new String(bytes, 0, Math.min(bytes.length, 64), StandardCharsets.US_ASCII);
		return head.contains("BEGIN PGP MESSAGE");
	}

	public static boolean isSecretKey(byte[] bytes) {
		if (bytes == null || bytes.length < 20) {
			return false;
		}
		String head = new String(bytes, 0, Math.min(bytes.length, 80), StandardCharsets.US_ASCII);
		return head.contains("BEGIN PGP PRIVATE KEY") || head.contains("BEGIN PGP SECRET KEY");
	}

	private static PGPPrivateKey extractPrivateKey(byte[] secretKeyArmor, char[] passphrase, long keyId) throws OpenPgpRejectedException {
		requirePassphrase(passphrase);
		ensureProvider();
		try {
			InputStream decoded = PGPUtil.getDecoderStream(new ByteArrayInputStream(secretKeyArmor));
			PGPSecretKeyRing ring = new PGPSecretKeyRing(decoded, new JcaKeyFingerprintCalculator());
			PGPSecretKey secretKey = keyId == 0L ? ring.getSecretKey() : ring.getSecretKey(keyId);
			if (secretKey == null) {
				secretKey = ring.getSecretKey();
			}
			return secretKey.extractPrivateKey(new JcePBESecretKeyDecryptorBuilder().setProvider(PROVIDER).build(passphrase));
		} catch (Exception e) {
			throw new OpenPgpRejectedException();
		}
	}

	private static PGPPublicKey readPublicKey(byte[] publicKeyArmor) throws IOException, PGPException {
		InputStream decoded = PGPUtil.getDecoderStream(new ByteArrayInputStream(publicKeyArmor));
		PGPPublicKeyRing ring = new PGPPublicKeyRing(decoded, new JcaKeyFingerprintCalculator());
		return ring.getPublicKey();
	}

	private static byte[] armorSecret(PGPSecretKeyRing ring) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ArmoredOutputStream armor = new ArmoredOutputStream(out)) {
			ring.encode(armor);
		}
		return out.toByteArray();
	}

	private static byte[] armorPublic(PGPPublicKey key) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ArmoredOutputStream armor = new ArmoredOutputStream(out)) {
			key.encode(armor);
		}
		return out.toByteArray();
	}

	private static void requirePassphrase(char[] passphrase) {
		if (passphrase == null || passphrase.length == 0) {
			throw new IllegalArgumentException("OpenPGP passphrase is empty");
		}
	}

	private static void ensureProvider() {
		if (Security.getProvider(PROVIDER) == null || !Security.getProvider(PROVIDER).getClass().equals(BouncyCastleProvider.class)) {
			Security.removeProvider(PROVIDER);
			Security.addProvider(new BouncyCastleProvider());
		}
	}
}
