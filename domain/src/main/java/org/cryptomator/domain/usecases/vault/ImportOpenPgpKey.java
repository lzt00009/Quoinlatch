package org.cryptomator.domain.usecases.vault;

import org.cryptomator.domain.exception.BackendException;
import org.cryptomator.domain.repository.CloudRepository;
import org.cryptomator.generator.Parameter;
import org.cryptomator.generator.UseCase;

@UseCase
class ImportOpenPgpKey {

	private final CloudRepository cloudRepository;
	private final byte[] armoredSecretKey;
	private final String pgpPassphrase;

	public ImportOpenPgpKey(CloudRepository cloudRepository, @Parameter byte[] armoredSecretKey, @Parameter String pgpPassphrase) {
		this.cloudRepository = cloudRepository;
		this.armoredSecretKey = armoredSecretKey;
		this.pgpPassphrase = pgpPassphrase;
	}

	public void execute() throws BackendException {
		cloudRepository.importOpenPgpKey(armoredSecretKey, pgpPassphrase);
	}
}
