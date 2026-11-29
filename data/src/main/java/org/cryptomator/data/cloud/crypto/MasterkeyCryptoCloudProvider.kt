package org.cryptomator.data.cloud.crypto

import com.google.common.base.Optional
import org.cryptomator.cryptolib.api.Cryptor
import org.cryptomator.cryptolib.api.CryptorProvider
import org.cryptomator.cryptolib.api.InvalidPassphraseException
import org.cryptomator.cryptolib.api.Masterkey
import org.cryptomator.cryptolib.api.UnsupportedVaultFormatException
import org.cryptomator.cryptolib.common.MasterkeyFileAccess
import org.cryptomator.data.cloud.crypto.VaultConfig.Companion.createVaultConfig
import org.cryptomator.data.cloud.crypto.VaultConfig.Companion.verify
import org.cryptomator.data.cloud.crypto.VaultConfig.VaultConfigBuilder
import org.cryptomator.domain.Cloud
import org.cryptomator.domain.CloudFile
import org.cryptomator.domain.CloudFolder
import org.cryptomator.domain.CloudNode
import org.cryptomator.domain.UnverifiedVaultConfig
import org.cryptomator.domain.Vault
import org.cryptomator.domain.exception.BackendException
import org.cryptomator.domain.exception.CancellationException
import org.cryptomator.domain.exception.FatalBackendException
import org.cryptomator.domain.exception.vaultconfig.MissingVaultConfigFileException
import org.cryptomator.domain.exception.vaultconfig.UnsupportedMasterkeyLocationException
import org.cryptomator.domain.repository.CloudContentRepository
import org.cryptomator.domain.usecases.ProgressAware
import org.cryptomator.domain.usecases.cloud.ByteArrayDataSource.Companion.from
import org.cryptomator.domain.usecases.cloud.Flag
import org.cryptomator.domain.exception.KeyFileUnlockRejectedException
import org.cryptomator.domain.exception.KeyFileUnlockUnavailableException
import org.cryptomator.domain.usecases.vault.UnlockToken
import org.cryptomator.util.crypto.KeyFileMasterkeyCipher
import org.cryptomator.util.crypto.KeyFileRejectedException
import org.cryptomator.util.crypto.KeyFileUnlockStore
import org.cryptomator.util.crypto.OpenPgpKeyFiles
import org.cryptomator.util.crypto.OpenPgpKeyRingStore
import org.cryptomator.util.crypto.OpenPgpRejectedException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.text.Normalizer

class MasterkeyCryptoCloudProvider(
	private val cloudContentRepository: CloudContentRepository<Cloud, CloudNode, CloudFolder, CloudFile>,  //
	private val cryptoCloudContentRepositoryFactory: CryptoCloudContentRepositoryFactory,  //
	private val secureRandom: SecureRandom, //
	private val keyFileUnlockStore: KeyFileUnlockStore, //
	private val openPgpKeyRingStore: OpenPgpKeyRingStore
) : CryptoCloudProvider {

	@Throws(BackendException::class)
	override fun create(location: CloudFolder, password: CharSequence): String {
		// Just for testing (id in VaultConfig is auto generated which makes sense while creating a vault but not for testing)
		return create(location, password, createVaultConfig())
	}

	// Visible for testing
	@Throws(BackendException::class)
	fun create(location: CloudFolder, password: CharSequence?, vaultConfigBuilder: VaultConfigBuilder): String {
		return Masterkey.generate(secureRandom).use { masterkey ->
			// 1. write masterkey:
			try {
				ByteArrayOutputStream().use { data ->
					MasterkeyFileAccess(CryptoConstants.PEPPER, secureRandom).persist(masterkey, data, password, CryptoConstants.DEFAULT_MASTERKEY_FILE_VERSION)
					cloudContentRepository.write(legacyMasterkeyFile(location), from(data.toByteArray()), ProgressAware.NO_OP_PROGRESS_AWARE_UPLOAD, false, data.size().toLong())
				}
			} catch (e: IOException) {
				throw FatalBackendException("Failed to write masterkey", e)
			}

			// 2. initialize vault:
			val vaultConfig = vaultConfigBuilder //
				.vaultFormat(CryptoConstants.MAX_VAULT_VERSION) //
				.cipherCombo(CryptoConstants.DEFAULT_CIPHER_COMBO) //
				.keyId(URI.create(String.format("%s:%s", CryptoConstants.MASTERKEY_SCHEME, CryptoConstants.MASTERKEY_FILE_NAME))) //
				.shorteningThreshold(CryptoConstants.DEFAULT_MAX_FILE_NAME) //
				.build()
			val encodedVaultConfig = vaultConfig.toToken(masterkey.encoded).toByteArray(StandardCharsets.UTF_8)
			val vaultFile = cloudContentRepository.file(location, CryptoConstants.VAULT_FILE_NAME)
			cloudContentRepository.write(vaultFile, from(encodedVaultConfig), ProgressAware.NO_OP_PROGRESS_AWARE_UPLOAD, false, encodedVaultConfig.size.toLong())

			// 3. create root folder:
			createRootFolder(location, cryptorFor(masterkey, vaultConfig.cipherCombo))

			RecoveryKeyFactory.createRecoveryKey(masterkey)
		}
	}

	@Throws(BackendException::class)
	private fun createRootFolder(location: CloudFolder, cryptor: Cryptor) {
		var dFolder = cloudContentRepository.folder(location, CryptoConstants.DATA_DIR_NAME)
		dFolder = cloudContentRepository.create(dFolder)
		val rootDirHash = cryptor.fileNameCryptor().hashDirectoryId(CryptoConstants.ROOT_DIR_ID)
		var lvl1Folder = cloudContentRepository.folder(dFolder, rootDirHash.substring(0, 2))
		lvl1Folder = cloudContentRepository.create(lvl1Folder)
		val lvl2Folder = cloudContentRepository.folder(lvl1Folder, rootDirHash.substring(2))
		cloudContentRepository.create(lvl2Folder)
	}

	@Throws(BackendException::class)
	override fun unlock(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, password: CharSequence, cancelledFlag: Flag): Vault {
		return unlock(createUnlockToken(vault, unverifiedVaultConfig), unverifiedVaultConfig, password, cancelledFlag)
	}

	@Throws(BackendException::class)
	override fun unlock(token: UnlockToken, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, password: CharSequence, cancelledFlag: Flag): Vault {
		val impl = token as UnlockTokenImpl
		return try {
			unlockWithLoadedMasterkey(impl.vault, unverifiedVaultConfig, impl.getKeyFile(password), impl.keyFileData, cancelledFlag)
		} catch (e: IOException) {
			throw FatalBackendException(e)
		}
	}

	/**
	 * Password decryption of masterkey.cryptomator is unchanged. This stores a second wrap of the same masterkey
	 * on this device, keyed by a key file the user keeps. The vault in the cloud stays a normal password vault.
	 */
	@Throws(BackendException::class)
	override fun createKeyFileUnlock(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, password: CharSequence, pgpPassphrase: CharSequence): ByteArray {
		val vaultId = vault.id ?: throw FatalBackendException("A key file can only be saved for a vault that is already stored")
		val passphrase = passphraseChars(pgpPassphrase)
		val keyFile = KeyFileMasterkeyCipher.generateKeyFile(secureRandom)
		try {
			val publicKey = publicKeyFor(passphrase)
			val token = createUnlockToken(vault, unverifiedVaultConfig) as UnlockTokenImpl
			token.getKeyFile(password).use { masterkey ->
				val copy = masterkey.encoded.copyOf()
				try {
					keyFileUnlockStore.save(vaultId, KeyFileMasterkeyCipher.wrap(copy, keyFile, secureRandom))
				} finally {
					copy.fill(0)
				}
			}
			return OpenPgpKeyFiles.encrypt(keyFile, publicKey, secureRandom)
		} catch (e: OpenPgpRejectedException) {
			throw KeyFileUnlockRejectedException()
		} catch (e: IOException) {
			throw FatalBackendException(e)
		} finally {
			keyFile.fill(0)
			passphrase.fill('\u0000')
		}
	}

	@Throws(BackendException::class)
	override fun importOpenPgpKey(armoredSecretKey: ByteArray, pgpPassphrase: CharSequence) {
		if (!OpenPgpKeyFiles.isSecretKey(armoredSecretKey)) {
			throw KeyFileUnlockRejectedException()
		}
		val passphrase = passphraseChars(pgpPassphrase)
		try {
			OpenPgpKeyFiles.requireUnlockable(armoredSecretKey, passphrase)
			openPgpKeyRingStore.save(OpenPgpKeyFiles.KeyMaterial(armoredSecretKey.copyOf(), OpenPgpKeyFiles.publicKeyFromSecret(armoredSecretKey)))
		} catch (e: OpenPgpRejectedException) {
			throw KeyFileUnlockRejectedException()
		} catch (e: IOException) {
			throw FatalBackendException(e)
		} finally {
			passphrase.fill('\u0000')
		}
	}

	@Throws(BackendException::class, IOException::class, OpenPgpRejectedException::class)
	private fun publicKeyFor(passphrase: CharArray): ByteArray {
		if (!openPgpKeyRingStore.exists()) {
			val material = OpenPgpKeyFiles.generate(passphrase, secureRandom)
			openPgpKeyRingStore.save(material)
			return material.publicKeyArmor
		}
		val secret = openPgpKeyRingStore.secretKey() ?: throw KeyFileUnlockUnavailableException()
		try {
			OpenPgpKeyFiles.requireUnlockable(secret, passphrase)
			return openPgpKeyRingStore.publicKey()
		} finally {
			secret.fill(0)
		}
	}

	@Throws(BackendException::class)
	private fun unwrapKeyFile(keyFile: ByteArray, pgpPassphrase: CharSequence): ByteArray {
		if (!OpenPgpKeyFiles.isArmoredMessage(keyFile)) {
			return keyFile.copyOf()
		}
		val secret = try {
			openPgpKeyRingStore.secretKey()
		} catch (e: IOException) {
			throw FatalBackendException(e)
		} ?: throw KeyFileUnlockUnavailableException()
		val passphrase = passphraseChars(pgpPassphrase)
		try {
			return OpenPgpKeyFiles.decrypt(keyFile, secret, passphrase)
		} catch (e: OpenPgpRejectedException) {
			throw KeyFileUnlockRejectedException()
		} finally {
			passphrase.fill('\u0000')
			secret.fill(0)
		}
	}

	private fun passphraseChars(passphrase: CharSequence): CharArray {
		val chars = CharArray(passphrase.length)
		for (i in passphrase.indices) {
			chars[i] = passphrase[i]
		}
		if (chars.isEmpty()) {
			throw KeyFileUnlockRejectedException()
		}
		return chars
	}

	override fun removeKeyFileUnlock(vault: Vault) {
		vault.id?.let { keyFileUnlockStore.delete(it) }
	}

	@Throws(BackendException::class)
	override fun unlockWithKeyFile(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, keyFile: ByteArray, pgpPassphrase: CharSequence, cancelledFlag: Flag): Vault {
		val vaultId = vault.id ?: throw KeyFileUnlockUnavailableException()
		val wrapped = try {
			keyFileUnlockStore.load(vaultId)
		} catch (e: IOException) {
			throw FatalBackendException(e)
		} ?: throw KeyFileUnlockUnavailableException()
		val wrapKey = unwrapKeyFile(keyFile, pgpPassphrase)
		val masterkeyBytes = try {
			KeyFileMasterkeyCipher.unwrap(wrapped, wrapKey)
		} catch (e: KeyFileRejectedException) {
			throw KeyFileUnlockRejectedException()
		} catch (e: IllegalArgumentException) {
			throw KeyFileUnlockRejectedException()
		} finally {
			wrapKey.fill(0)
		}
		return try {
			val token = createUnlockToken(vault, unverifiedVaultConfig) as UnlockTokenImpl
			unlockWithLoadedMasterkey(vault, unverifiedVaultConfig, Masterkey(masterkeyBytes), token.keyFileData, cancelledFlag)
		} catch (e: IOException) {
			throw FatalBackendException(e)
		} finally {
			masterkeyBytes.fill(0)
			wrapped.fill(0)
		}
	}

	@Throws(BackendException::class, IOException::class)
	private fun unlockWithLoadedMasterkey(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, masterkey: Masterkey, keyFileData: ByteArray, cancelledFlag: Flag): Vault {
		val vaultFormat: Int
		val shorteningThreshold: Int
		val cryptor: Cryptor
		if (unverifiedVaultConfig.isPresent) {
			val vaultConfig = verify(masterkey.encoded, unverifiedVaultConfig.get())
			vaultFormat = vaultConfig.vaultFormat
			assertVaultVersionIsSupported(vaultConfig.vaultFormat)
			shorteningThreshold = vaultConfig.shorteningThreshold
			cryptor = cryptorFor(masterkey, vaultConfig.cipherCombo)
		} else {
			vaultFormat = MasterkeyFileAccess.readAllegedVaultVersion(keyFileData)
			assertLegacyVaultVersionIsSupported(vaultFormat)
			shorteningThreshold = if (vaultFormat > 6) CryptoConstants.DEFAULT_MAX_FILE_NAME else CryptoImplVaultFormatPre7.SHORTENING_THRESHOLD
			cryptor = cryptorFor(masterkey, CryptorProvider.Scheme.SIV_CTRMAC)
		}
		if (cancelledFlag.get()) {
			throw CancellationException()
		}
		// a vault that unlocks with a password or a key file isn't a Hub vault
		val unlocked = Vault.aCopyOf(vault) //
			.withUnlocked(true) //
			.withFormat(vaultFormat) //
			.withShorteningThreshold(shorteningThreshold) //
			.withHubVault(false) //
			.withHubPaidLicense(false) //
			.build()
		cryptoCloudContentRepositoryFactory.registerCryptor(unlocked, cryptor)
		return unlocked
	}

	override fun unlock(vault: Vault, unverifiedVaultConfig: UnverifiedVaultConfig, vaultKeyJwe: String, userKeyJwe: String, cancelledFlag: Flag): Vault {
		throw UnsupportedOperationException("Password based vaults do not support hub unlock")
	}

	@Throws(BackendException::class)
	override fun createUnlockToken(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>): UnlockTokenImpl {
		val vaultLocation = vaultLocation(vault)
		return if (unverifiedVaultConfig.isPresent) {
			createUnlockToken(vault, masterkeyFile(vaultLocation, unverifiedVaultConfig.get()))
		} else {
			createUnlockToken(vault, legacyMasterkeyFile(vaultLocation))
		}
	}

	@Throws(BackendException::class)
	private fun masterkeyFile(vaultLocation: CloudFolder, unverifiedVaultConfig: UnverifiedVaultConfig): CloudFile {
		val path = unverifiedVaultConfig.keyId.schemeSpecificPart
		if (path != CryptoConstants.MASTERKEY_FILE_NAME) {
			throw UnsupportedMasterkeyLocationException(unverifiedVaultConfig)
		}
		return cloudContentRepository.file(vaultLocation, path)
	}

	@Throws(BackendException::class)
	private fun legacyMasterkeyFile(location: CloudFolder): CloudFile {
		return cloudContentRepository.file(location, CryptoConstants.MASTERKEY_FILE_NAME)
	}

	@Throws(BackendException::class)
	private fun createUnlockToken(vault: Vault, location: CloudFile): UnlockTokenImpl {
		val keyFileData = readKeyFileData(location)
		return UnlockTokenImpl(vault, secureRandom, keyFileData)
	}

	@Throws(BackendException::class)
	private fun readKeyFileData(masterkeyFile: CloudFile): ByteArray {
		val data = ByteArrayOutputStream()
		cloudContentRepository.read(masterkeyFile, data, ProgressAware.NO_OP_PROGRESS_AWARE_DOWNLOAD)
		return data.toByteArray()
	}

	// Visible for testing
	fun cryptorFor(keyFile: Masterkey?, vaultCipherCombo: CryptorProvider.Scheme): Cryptor {
		return CryptorProvider.forScheme(vaultCipherCombo).provide(keyFile, secureRandom)
	}

	@Throws(BackendException::class)
	override fun isVaultPasswordValid(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, password: CharSequence): Boolean {
		return try {
			// create a cryptor, which checks the password, then destroy it immediately
			val unlockToken = createUnlockToken(vault, unverifiedVaultConfig)
			unlockToken.getKeyFile(password).use { masterkey ->
				val vaultCipherCombo = if (unverifiedVaultConfig.isPresent) {
					val vaultConfig = verify(masterkey.encoded, unverifiedVaultConfig.get())
					assertVaultVersionIsSupported(vaultConfig.vaultFormat)
					vaultConfig.cipherCombo
				} else {
					val vaultVersion = MasterkeyFileAccess.readAllegedVaultVersion(unlockToken.keyFileData)
					assertLegacyVaultVersionIsSupported(vaultVersion)
					CryptorProvider.Scheme.SIV_CTRMAC
				}
				cryptorFor(masterkey, vaultCipherCombo).destroy()
			}
			true
		} catch (e: InvalidPassphraseException) {
			false
		} catch (e: IOException) {
			throw FatalBackendException(e)
		}
	}

	@Throws(BackendException::class)
	override fun recoveryKey(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, password: CharSequence): String {
		return try {
			createUnlockToken(vault, unverifiedVaultConfig).getKeyFile(password).use { masterkey ->
				// no vault version check: the recovery key does not depend on the vault format
				if (unverifiedVaultConfig.isPresent) {
					verify(masterkey.encoded, unverifiedVaultConfig.get())
				}
				RecoveryKeyFactory.createRecoveryKey(masterkey)
			}
		} catch (e: IOException) {
			throw FatalBackendException(e)
		}
	}

	override fun lock(vault: Vault) {
		cryptoCloudContentRepositoryFactory.deregisterCryptor(vault)
	}

	private fun assertVaultVersionIsSupported(version: Int) {
		if (version < CryptoConstants.MIN_VAULT_VERSION) {
			throw UnsupportedVaultFormatException(version, CryptoConstants.MIN_VAULT_VERSION)
		} else if (version > CryptoConstants.MAX_VAULT_VERSION) {
			throw UnsupportedVaultFormatException(version, CryptoConstants.MAX_VAULT_VERSION)
		}
	}

	private fun assertLegacyVaultVersionIsSupported(version: Int) {
		when {
			version < CryptoConstants.MIN_VAULT_VERSION -> {
				throw UnsupportedVaultFormatException(version, CryptoConstants.MIN_VAULT_VERSION)
			}
			version == CryptoConstants.DEFAULT_MASTERKEY_FILE_VERSION -> {
				throw MissingVaultConfigFileException()
			}
			version > CryptoConstants.MAX_VAULT_VERSION_WITHOUT_VAULT_CONFIG -> {
				throw UnsupportedVaultFormatException(version, CryptoConstants.MAX_VAULT_VERSION_WITHOUT_VAULT_CONFIG)
			}
		}
	}

	@Throws(BackendException::class)
	override fun changePassword(vault: Vault, unverifiedVaultConfig: Optional<UnverifiedVaultConfig>, oldPassword: String, newPassword: String) {
		val vaultLocation = vaultLocation(vault)
		val masterkeyFile = if (unverifiedVaultConfig.isPresent) {
			masterkeyFile(vaultLocation, unverifiedVaultConfig.get())
		} else {
			legacyMasterkeyFile(vaultLocation)
		}
		val dataOutputStream = ByteArrayOutputStream()
		cloudContentRepository.read(masterkeyFile, dataOutputStream, ProgressAware.NO_OP_PROGRESS_AWARE_DOWNLOAD)
		val data = dataOutputStream.toByteArray()
		val vaultVersion: Int
		if (unverifiedVaultConfig.isPresent) {
			vaultVersion = unverifiedVaultConfig.get().vaultFormat
			assertVaultVersionIsSupported(vaultVersion)
		} else {
			try {
				vaultVersion = MasterkeyFileAccess.readAllegedVaultVersion(data)
				assertLegacyVaultVersionIsSupported(vaultVersion)
			} catch (e: IOException) {
				throw FatalBackendException("Failed to read legacy vault version", e)
			}
		}
		createBackupMasterKeyFile(data, masterkeyFile)
		createNewMasterKeyFile(data, vaultVersion, oldPassword, newPassword, masterkeyFile)
	}

	@Throws(BackendException::class)
	private fun vaultLocation(vault: Vault): CloudFolder {
		return cloudContentRepository.resolve(vault.cloud, vault.path)
	}

	@Throws(BackendException::class)
	private fun createBackupMasterKeyFile(data: ByteArray, masterkeyFile: CloudFile) {
		cloudContentRepository.write(masterkeyBackupFile(masterkeyFile, data), from(data), ProgressAware.NO_OP_PROGRESS_AWARE_UPLOAD, true, data.size.toLong())
	}

	@Throws(BackendException::class)
	private fun masterkeyBackupFile(masterkeyFile: CloudFile, data: ByteArray): CloudFile {
		val fileName = masterkeyFile.name + BackupFileIdSuffixGenerator.generate(data) + CryptoConstants.MASTERKEY_BACKUP_FILE_EXT
		return cloudContentRepository.file(masterkeyFile.parent, fileName)
	}

	@Throws(BackendException::class)
	private fun createNewMasterKeyFile(data: ByteArray, vaultVersion: Int, oldPassword: String, newPassword: String, masterkeyFile: CloudFile) {
		try {
			val newMasterKeyFile = MasterkeyFileAccess(CryptoConstants.PEPPER, secureRandom) //
				.changePassphrase(data, normalizePassword(oldPassword, vaultVersion), normalizePassword(newPassword, vaultVersion))
			cloudContentRepository.write(
				masterkeyFile,  //
				from(newMasterKeyFile),  //
				ProgressAware.NO_OP_PROGRESS_AWARE_UPLOAD,  //
				true,  //
				newMasterKeyFile.size.toLong()
			)
		} catch (e: IOException) {
			throw FatalBackendException("Failed to read legacy vault version", e)
		}
	}

	private fun normalizePassword(password: CharSequence, vaultVersion: Int): CharSequence {
		return if (vaultVersion >= CryptoConstants.VERSION_WITH_NORMALIZED_PASSWORDS) {
			Normalizer.normalize(password, Normalizer.Form.NFC)
		} else {
			password
		}
	}

	class UnlockTokenImpl(private val vault: Vault, private val secureRandom: SecureRandom, val keyFileData: ByteArray) : UnlockToken {

		override fun getVault(): Vault {
			return vault
		}

		@Throws(IOException::class)
		fun getKeyFile(password: CharSequence?): Masterkey {
			return MasterkeyFileAccess(CryptoConstants.PEPPER, secureRandom).load(ByteArrayInputStream(keyFileData), password)
		}
	}
}
