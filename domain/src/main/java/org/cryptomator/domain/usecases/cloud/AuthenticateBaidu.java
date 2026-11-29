package org.cryptomator.domain.usecases.cloud;

import org.cryptomator.domain.BaiduCloud;
import org.cryptomator.domain.exception.BackendException;
import org.cryptomator.domain.repository.BaiduRepository;
import org.cryptomator.generator.Parameter;
import org.cryptomator.generator.UseCase;

@UseCase
class AuthenticateBaidu {

	private final BaiduRepository baiduRepository;
	private final String authorizationCode;

	public AuthenticateBaidu(BaiduRepository baiduRepository, @Parameter String authorizationCode) {
		this.baiduRepository = baiduRepository;
		this.authorizationCode = authorizationCode;
	}

	public BaiduCloud execute() throws BackendException {
		return baiduRepository.authenticate(authorizationCode);
	}
}
