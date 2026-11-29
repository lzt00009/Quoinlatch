package org.cryptomator.data.cloud.baidu;

import android.content.Context;

import org.cryptomator.data.BuildConfig;
import org.cryptomator.data.repository.CloudContentRepositoryFactory;
import org.cryptomator.domain.BaiduCloud;
import org.cryptomator.domain.Cloud;
import org.cryptomator.domain.repository.CloudContentRepository;

import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.OkHttpClient;

import static org.cryptomator.domain.CloudType.BAIDU;

@Singleton
public class BaiduCloudContentRepositoryFactory implements CloudContentRepositoryFactory {

	private final Context context;
	private final BaiduTokenStore tokenStore;

	@Inject
	public BaiduCloudContentRepositoryFactory(Context context, BaiduTokenStore tokenStore) {
		this.context = context;
		this.tokenStore = tokenStore;
	}

	@Override
	public boolean supports(Cloud cloud) {
		return cloud.type() == BAIDU;
	}

	@Override
	public CloudContentRepository<BaiduCloud, BaiduNode, BaiduFolder, BaiduFile> cloudContentRepositoryFor(Cloud cloud) {
		BaiduCloud baiduCloud = (BaiduCloud) cloud;
		OkHttpClient http = BaiduHttpClient.INSTANCE.create();
		BaiduApi api = new BaiduApi(http);
		BaiduOAuth oAuth = new BaiduOAuth(http, BuildConfig.BAIDU_APP_KEY, BuildConfig.BAIDU_SECRET_KEY, BaiduOAuth.REDIRECT_URI);
		return new BaiduCloudContentRepository(baiduCloud, new BaiduSession(baiduCloud, api, tokenStore, oAuth), tokenStore, context);
	}
}
