package org.cryptomator.presentation.presenter

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.google.common.base.Optional
import org.cryptomator.data.util.NetworkConnectionCheck
import org.cryptomator.domain.di.PerView
import org.cryptomator.domain.usecases.DoUpdateCheckUseCase
import org.cryptomator.domain.usecases.DoUpdateUseCase
import org.cryptomator.domain.usecases.NoOpResultHandler
import org.cryptomator.domain.usecases.UpdateCheck
import org.cryptomator.presentation.R
import org.cryptomator.presentation.exception.ExceptionHandlers
import org.cryptomator.presentation.model.ProgressModel
import org.cryptomator.presentation.ui.activity.view.CryptomatorVariantsView
import org.cryptomator.presentation.util.FileUtil
import javax.inject.Inject

@PerView
class CryptomatorVariantsPresenter @Inject constructor(
	//
	exceptionMappings: ExceptionHandlers,  //
	private val updateCheckUseCase: DoUpdateCheckUseCase,  //
	private val updateUseCase: DoUpdateUseCase,  //
	private val networkConnectionCheck: NetworkConnectionCheck,  //
	private val fileUtil: FileUtil,  //
) : Presenter<CryptomatorVariantsView>(exceptionMappings) {

	private val fDroidPackageName = "org.fdroid.fdroid"

	fun onInstallMainFDroidVariantClicked() {
		notThisBuild()
	}

	fun onAddRepoClicked() {
		notThisBuild()
	}

	fun onInstallFDroidVariantClicked() {
		notThisBuild()
	}

	private fun notThisBuild() {
		Toast.makeText(context(), R.string.screen_variants_not_official, Toast.LENGTH_LONG).show()
	}

	fun onInstallWebsiteVariantClicked() {
		notThisBuild()
		if (false && networkConnectionCheck.isPresent) {
			view?.showProgress(ProgressModel.GENERIC)

			updateCheckUseCase //
				.withVersion("0.0.0")
				.run(object : NoOpResultHandler<Optional<UpdateCheck>>() {
					override fun onSuccess(result: Optional<UpdateCheck>) {
						installUpdate()
					}

					override fun onError(e: Throwable) {
						view?.showProgress(ProgressModel.COMPLETED)
						showError(e)
					}
				})
		} else {
			Toast.makeText(context(), R.string.error_update_no_internet, Toast.LENGTH_SHORT).show()
		}
	}

	private fun installUpdate() {
		val uri = fileUtil.contentUriForNewTempFile("cryptomator.apk")
		val file = fileUtil.tempFile("cryptomator.apk")

		updateUseCase //
			.withFile(file) //
			.run(object : NoOpResultHandler<Void?>() {
				override fun onError(e: Throwable) {
					showError(e)
				}

				override fun onSuccess(result: Void?) {
					super.onSuccess(result)
					val intent = Intent(Intent.ACTION_VIEW)
					intent.setDataAndType(uri, "application/vnd.android.package-archive")
					intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
					intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
					context().startActivity(intent)
				}

				override fun onFinished() {
					view?.showProgress(ProgressModel.COMPLETED)
				}
			})
	}

	init {
		unsubscribeOnDestroy(updateCheckUseCase, updateUseCase)
	}
}
