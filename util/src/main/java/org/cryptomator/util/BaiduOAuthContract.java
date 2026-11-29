package org.cryptomator.util;

/**
 * Public Baidu OAuth values shared by the sign-in screen and the cloud client.
 * The app secret is not here.
 */
public final class BaiduOAuthContract {

	public static final String AUTHORIZE_URL = "https://openapi.baidu.com/oauth/2.0/authorize";
	public static final String REDIRECT_URI = "cryptomatorfork://oauth";
	public static final String SCOPE = "basic,netdisk";

	private BaiduOAuthContract() {
	}
}
