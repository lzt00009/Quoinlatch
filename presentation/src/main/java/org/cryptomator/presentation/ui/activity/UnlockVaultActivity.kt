package org.cryptomator.presentation.ui.activity

import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import org.cryptomator.domain.UnverifiedHubVaultConfig
import org.cryptomator.domain.UnverifiedVaultConfig
import org.cryptomator.domain.Vault
import org.cryptomator.generator.Activity
import org.cryptomator.generator.InjectIntent
import org.cryptomator.presentation.R
import org.cryptomator.presentation.databinding.ActivityUnlockVaultBinding
import org.cryptomator.presentation.intent.UnlockVaultIntent
import org.cryptomator.presentation.model.VaultModel
import org.cryptomator.presentation.presenter.UnlockVaultPresenter
import org.cryptomator.presentation.ui.activity.view.UnlockVaultView
import org.cryptomator.presentation.ui.dialog.BiometricAuthKeyInvalidatedDialog
import org.cryptomator.presentation.ui.dialog.ChangePasswordDialog
import org.cryptomator.presentation.ui.dialog.CreateHubDeviceDialog
import org.cryptomator.presentation.ui.dialog.EnterPasswordDialog
import org.cryptomator.presentation.ui.dialog.HubCheckHostAuthenticityDialog
import org.cryptomator.presentation.ui.dialog.HubLicenseUpgradeRequiredDialog
import org.cryptomator.presentation.ui.dialog.HubUserSetupRequiredDialog
import org.cryptomator.presentation.ui.dialog.HubVaultAccessForbiddenDialog
import org.cryptomator.presentation.ui.dialog.HubVaultArchivedDialog
import org.cryptomator.presentation.ui.dialog.RecoveryKeyDialog
import org.cryptomator.presentation.ui.dialog.RecoveryKeyPasswordDialog
import org.cryptomator.presentation.ui.dialog.VaultNotFoundDialog
import org.cryptomator.presentation.ui.fragment.UnlockVaultFragment
import org.cryptomator.presentation.util.BiometricAuthentication
import org.cryptomator.presentation.util.KeyFileDocuments
import javax.inject.Inject

@Activity
class UnlockVaultActivity : BaseActivity<ActivityUnlockVaultBinding>(ActivityUnlockVaultBinding::inflate), //
	UnlockVaultView, //
	EnterPasswordDialog.Callback, //
	BiometricAuthentication.Callback, //
	BiometricAuthKeyInvalidatedDialog.Callback, //
	ChangePasswordDialog.Callback, //
	RecoveryKeyPasswordDialog.Callback, //
	RecoveryKeyDialog.Callback, //
	VaultNotFoundDialog.Callback, //
	CreateHubDeviceDialog.Callback, //
	HubUserSetupRequiredDialog.Callback, //
	HubVaultArchivedDialog.Callback, //
	HubLicenseUpgradeRequiredDialog.Callback, //
	HubVaultAccessForbiddenDialog.Callback, //
	HubCheckHostAuthenticityDialog.Callback {

	@Inject
	lateinit var presenter: UnlockVaultPresenter

	@InjectIntent
	lateinit var unlockVaultIntent: UnlockVaultIntent


	private lateinit var biometricAuthentication: BiometricAuthentication

	override fun finish() {
		super.finish()
		overridePendingTransition(0, 0)
	}

	override fun showEnterPasswordDialog(vault: VaultModel) {
		showDialog(EnterPasswordDialog.newInstance(vault))
	}

	@RequiresApi(api = Build.VERSION_CODES.M)
	override fun showBiometricDialog(vault: VaultModel) {
		biometricAuthentication = BiometricAuthentication(this, context(), BiometricAuthentication.CryptoMode.DECRYPT, presenter.useConfirmationInFaceUnlockBiometricAuthentication())
		biometricAuthentication.startListening(unlockVaultFragment(), vault)
	}

	@RequiresApi(api = Build.VERSION_CODES.M)
	override fun getEncryptedPasswordWithBiometricAuthentication(vaultModel: VaultModel) {
		biometricAuthentication = BiometricAuthentication(this, context(), BiometricAuthentication.CryptoMode.ENCRYPT, presenter.useConfirmationInFaceUnlockBiometricAuthentication())
		biometricAuthentication.startListening(unlockVaultFragment(), vaultModel)
	}

	override fun showBiometricAuthKeyInvalidatedDialog() {
		showDialog(BiometricAuthKeyInvalidatedDialog.newInstance())
	}

	@RequiresApi(api = Build.VERSION_CODES.M)
	override fun cancelBasicAuthIfRunning() {
		biometricAuthentication.stopListening()
	}

	@RequiresApi(api = Build.VERSION_CODES.M)
	override fun stoppedBiometricAuthDuringCloudAuthentication(): Boolean {
		return biometricAuthentication.stoppedBiometricAuthDuringCloudAuthentication()
	}

	private var pendingKeyFile: ByteArray? = null
	private var pendingVault: VaultModel? = null

	private val openKeyFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
		val vault = pendingVault ?: return@registerForActivityResult
		if (uri == null) {
			return@registerForActivityResult
		}
		try {
			val bytes = KeyFileDocuments.read(this, uri)
			presenter.consumeKeyFilePick(vault, bytes)
		} catch (e: Exception) {
			presenter.showError(e)
		}
	}

	private val saveKeyFile = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
		val bytes = pendingKeyFile
		pendingKeyFile = null
		val vault = pendingVault
		if (bytes == null) {
			return@registerForActivityResult
		}
		try {
			if (uri == null || vault == null) {
				vault?.let { presenter.onKeyFileSaveCancelled(it) }
			} else {
				KeyFileDocuments.write(this, uri, bytes)
				presenter.onKeyFileSaved()
			}
		} catch (e: Exception) {
			presenter.onKeyFileSaveCancelled(vault ?: return@registerForActivityResult)
		} finally {
			bytes.fill(0)
		}
	}

	override fun onUnlockClick(vaultModel: VaultModel, password: String) {
		presenter.onUnlockClick(vaultModel, password)
	}

	override fun onUnlockWithKeyFileClick(vaultModel: VaultModel, pgpPassphrase: String) {
		pendingVault = vaultModel
		presenter.onUnlockWithKeyFileClick(vaultModel, pgpPassphrase)
	}

	override fun onSaveKeyFileClick(vaultModel: VaultModel, password: String, pgpPassphrase: String) {
		pendingVault = vaultModel
		presenter.onSaveKeyFileClick(vaultModel, password, pgpPassphrase)
	}

	override fun onImportOpenPgpKeyClick(vaultModel: VaultModel, pgpPassphrase: String) {
		pendingVault = vaultModel
		presenter.onImportOpenPgpKeyClick(vaultModel, pgpPassphrase)
	}

	override fun pickKeyFile() {
		openKeyFile.launch(arrayOf("*/*"))
	}

	override fun saveKeyFile(bytes: ByteArray) {
		pendingKeyFile?.fill(0)
		pendingKeyFile = bytes
		saveKeyFile.launch("vault-keyfile.bin")
	}

	override fun onUnlockCanceled() {
		presenter.onUnlockCanceled()
	}

	override fun onBiometricAuthenticated(vault: VaultModel) {
		presenter.onBiometricAuthenticationSucceeded(vault)
	}

	override fun onBiometricAuthenticationFailed(vault: VaultModel) {
		val vaultWithoutPassword = Vault.aCopyOf(vault.toVault()).withSavedPassword(null, null).build()
		when (unlockVaultIntent.vaultAction()) {
			UnlockVaultIntent.VaultAction.CHANGE_PASSWORD -> presenter.saveVaultAfterChangePasswordButFailedBiometricAuth(vaultWithoutPassword)
			else -> {
				if (!presenter.startedUsingPrepareUnlock()) {
					presenter.startPrepareUnlockUseCase(vaultWithoutPassword)
				}
				showEnterPasswordDialog(VaultModel(vaultWithoutPassword))
			}
		}
	}

	override fun onBiometricKeyInvalidated(vault: VaultModel) {
		presenter.onBiometricKeyInvalidated()
	}

	private fun unlockVaultFragment(): UnlockVaultFragment = //
		getCurrentFragment(R.id.fragment_container) as UnlockVaultFragment

	override fun showChangePasswordDialog(vaultModel: VaultModel, unverifiedVaultConfig: UnverifiedVaultConfig?) {
		showDialog(ChangePasswordDialog.newInstance(vaultModel, unverifiedVaultConfig))
	}

	override fun showRecoveryKeyPasswordDialog(vaultModel: VaultModel, unverifiedVaultConfig: UnverifiedVaultConfig?) {
		showDialog(RecoveryKeyPasswordDialog.newInstance(vaultModel, unverifiedVaultConfig))
	}

	override fun showRecoveryKeyDialog(vaultModel: VaultModel, recoveryKey: String) {
		showDialog(RecoveryKeyDialog.newInstance(vaultModel.name, recoveryKey))
	}

	override fun showCreateHubDeviceDialog(vaultModel: VaultModel, unverifiedVaultConfig: UnverifiedHubVaultConfig) {
		showDialog(CreateHubDeviceDialog.newInstance(vaultModel, unverifiedVaultConfig))
	}

	override fun showHubUserSetupRequiredDialog(unverifiedHubVaultConfig: UnverifiedHubVaultConfig) {
		showDialog(HubUserSetupRequiredDialog.newInstance(unverifiedHubVaultConfig))
	}

	override fun showHubLicenseUpgradeRequiredDialog() {
		showDialog(HubLicenseUpgradeRequiredDialog.newInstance())
	}

	override fun showHubVaultAccessForbiddenDialog() {
		showDialog(HubVaultAccessForbiddenDialog.newInstance())
	}

	override fun showHubVaultIsArchivedDialog() {
		showDialog(HubVaultArchivedDialog.newInstance())
	}

	override fun onChangePasswordClick(vaultModel: VaultModel, unverifiedVaultConfig: UnverifiedVaultConfig?, oldPassword: String, newPassword: String) {
		presenter.onChangePasswordClick(vaultModel, unverifiedVaultConfig, oldPassword, newPassword)
	}

	override fun onChangePasswordCanceled() {
		presenter.onChangePasswordCanceled()
	}

	override fun onShowRecoveryKeyClick(vaultModel: VaultModel, unverifiedVaultConfig: UnverifiedVaultConfig?, password: String) {
		presenter.onShowRecoveryKeyClick(vaultModel, unverifiedVaultConfig, password)
	}

	override fun onShowRecoveryKeyCanceled() {
		finish()
	}

	override fun onRecoveryKeyDialogFinished() {
		finish()
	}

	override fun onDeleteMissingVaultClicked(vault: Vault) {
		presenter.onDeleteMissingVaultClicked(vault)
	}

	override fun onCancelMissingVaultClicked(vault: Vault) {
		presenter.onCancelMissingVaultClicked(vault)
	}

	override fun onCreateHubDeviceClicked(vaultModel: VaultModel, unverifiedVaultConfig: UnverifiedHubVaultConfig, deviceName: String, setupCode: String) {
		presenter.onCreateHubDeviceClick(vaultModel, unverifiedVaultConfig, deviceName, setupCode)
	}

	override fun onCreateHubDeviceCanceled() {
		finish()
	}

	override fun onGoToHubProfileClicked(unverifiedVaultConfig: UnverifiedHubVaultConfig) {
		presenter.onGoToHubProfileClicked(unverifiedVaultConfig)
	}

	override fun onCancelHubUserSetupClicked() {
		finish()
	}

	override fun onHubVaultArchivedDialogFinished() {
		finish()
	}

	override fun onHubLicenseUpgradeRequiredDialogFinished() {
		finish()
	}

	override fun onVaultAccessForbiddenDialogFinished() {
		finish()
	}

	override fun onBiometricAuthKeyInvalidatedDialogFinished() {
		finish()
	}

	override fun onHubCheckHostsAllowed(unverifiedHubVaultConfig: UnverifiedHubVaultConfig, vault: Vault) {
		presenter.onHubCheckHostsAllowed(unverifiedHubVaultConfig, vault)
	}

	override fun onHubCheckHostsDenied(unverifiedHubVaultConfig: UnverifiedHubVaultConfig) {
		finish()
	}

}
