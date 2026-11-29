package org.cryptomator.domain.usecases.cloud;

import org.cryptomator.domain.BaiduCloud;
import org.cryptomator.domain.exception.BackendException;
import org.cryptomator.domain.repository.BaiduRepository;
import org.cryptomator.generator.Parameter;
import org.cryptomator.generator.UseCase;

@UseCase
class ReauthenticateBaidu {

	private final BaiduRepository baiduRepository;
	private final BaiduCloud cloud;
	private final String authorizationCode;

	public ReauthenticateBaidu(BaiduRepository baiduRepository, @Parameter BaiduCloud cloud, @Parameter String authorizationCode) {
		this.baiduRepository = baiduRepository;
		this.cloud = cloud;
		this.authorizationCode = authorizationCode;
	}

	public BaiduCloud execute() throws BackendException {
		return baiduRepository.reauthenticate(cloud, authorizationCode);
	}
}
