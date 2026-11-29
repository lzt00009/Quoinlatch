package org.cryptomator.domain.usecases.vault;

import com.google.common.base.Optional;

import org.cryptomator.domain.UnverifiedVaultConfig;
import org.cryptomator.domain.Vault;
import org.cryptomator.domain.exception.BackendException;
import org.cryptomator.domain.repository.CloudRepository;
import org.cryptomator.generator.Parameter;
import org.cryptomator.generator.UseCase;

@UseCase
class CreateVaultKeyFile {

	private final CloudRepository cloudRepository;
	private final Vault vault;
	private final Optional<UnverifiedVaultConfig> unverifiedVaultConfig;
	private final String password;
	private final String pgpPassphrase;

	public CreateVaultKeyFile(CloudRepository cloudRepository, @Parameter Vault vault, @Parameter Optional<UnverifiedVaultConfig> unverifiedVaultConfig, @Parameter String password, @Parameter String pgpPassphrase) {
		this.cloudRepository = cloudRepository;
		this.vault = vault;
		this.unverifiedVaultConfig = unverifiedVaultConfig;
		this.password = password;
		this.pgpPassphrase = pgpPassphrase;
	}

	public byte[] execute() throws BackendException {
		return cloudRepository.createKeyFileUnlock(vault, unverifiedVaultConfig, password, pgpPassphrase);
	}
}
