package org.cryptomator.presentation.ui.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.widget.Toast
import org.cryptomator.generator.Activity
import org.cryptomator.util.BaiduOAuthContract
import org.cryptomator.presentation.BuildConfig
import org.cryptomator.presentation.R
import org.cryptomator.presentation.databinding.ActivityLayoutBinding
import org.cryptomator.presentation.presenter.CloudConnectionListPresenter
import java.util.UUID
import timber.log.Timber

@Activity
class AuthenticateBaiduActivity : BaseActivity<ActivityLayoutBinding>(ActivityLayoutBinding::inflate) {

	private val startAuthenticationRequestCode = 1244
	private val redirectTimeoutAfterAuthenticationAndResumed = 1000L

	private var cancelAuthenticationHandler: Handler = Handler()
	private var oAuthResultReceived = false
	private var oAuthState: String? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		oAuthState = savedInstanceState?.getString(OAUTH_STATE)
		super.onCreate(savedInstanceState)
	}

	override fun setupView() {
		if (intent.data != null) {
			handleRedirect(intent)
			return
		}
		if (oAuthState != null) {
			return
		}
		if (BuildConfig.BAIDU_APP_KEY.isBlank()) {
			Toast.makeText(this, R.string.error_baidu_credentials_missing, Toast.LENGTH_LONG).show()
			finish()
			return
		}
		val state = UUID.randomUUID().toString()
		oAuthState = state
		val uri = Uri.parse(BaiduOAuthContract.AUTHORIZE_URL)
			.buildUpon()
			.appendQueryParameter("response_type", "code")
			.appendQueryParameter("client_id", BuildConfig.BAIDU_APP_KEY)
			.appendQueryParameter("redirect_uri", BaiduOAuthContract.REDIRECT_URI)
			.appendQueryParameter("scope", BaiduOAuthContract.SCOPE)
			.appendQueryParameter("display", "mobile")
			.appendQueryParameter("state", state)
			.build()
		startActivityForResult(Intent(Intent.ACTION_VIEW, uri), startAuthenticationRequestCode)
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putString(OAUTH_STATE, oAuthState)
	}

	override fun onActivityResult(requestCode: Int, resultCode: Int, intent: Intent?) {
		super.onActivityResult(requestCode, resultCode, intent)
		if (requestCode == startAuthenticationRequestCode) {
			cancelAuthenticationHandler.postDelayed({
				if (!oAuthResultReceived) {
					Toast.makeText(context(), R.string.error_authentication_failed, Toast.LENGTH_SHORT).show()
					finish()
				}
			}, redirectTimeoutAfterAuthenticationAndResumed)
		}
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		handleRedirect(intent)
	}

	private fun handleRedirect(intent: Intent) {
		intent.data?.let {
			if (it.scheme == "cryptomatorfork" && it.host == "oauth") {
				oAuthResultReceived = true
				val code = it.getQueryParameter("code")
				if (code != null && it.getQueryParameter("state") == oAuthState) {
					val result = Intent()
					result.putExtra(CloudConnectionListPresenter.BAIDU_OAUTH_AUTH_CODE, code)
					setResult(android.app.Activity.RESULT_OK, result)
				} else {
					Toast.makeText(this, R.string.error_authentication_failed, Toast.LENGTH_LONG).show()
					Timber.tag("AuthenticateBaidu").i("Baidu redirect was rejected")
				}
				finish()
			}
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		cancelAuthenticationHandler.removeCallbacksAndMessages(null)
	}

	companion object {

		private const val OAUTH_STATE = "oAuthState"
	}
}
