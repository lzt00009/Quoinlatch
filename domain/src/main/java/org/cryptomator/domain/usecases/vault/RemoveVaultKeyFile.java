package org.cryptomator.domain.usecases.vault;

import org.cryptomator.domain.Vault;
import org.cryptomator.domain.exception.BackendException;
import org.cryptomator.domain.repository.CloudRepository;
import org.cryptomator.generator.Parameter;
import org.cryptomator.generator.UseCase;

@UseCase
class RemoveVaultKeyFile {

	private final CloudRepository cloudRepository;
	private final Vault vault;

	public RemoveVaultKeyFile(CloudRepository cloudRepository, @Parameter Vault vault) {
		this.cloudRepository = cloudRepository;
		this.vault = vault;
	}

	public void execute() throws BackendException {
		cloudRepository.removeKeyFileUnlock(vault);
	}
}
