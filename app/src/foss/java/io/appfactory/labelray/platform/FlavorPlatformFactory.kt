package io.appfactory.labelray.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        val appContext = context.applicationContext
        return FossLocalAccountRepository(appContext)
    }

    fun createLabelVisionEngine(context: Context): LabelVisionEngine {
        val appContext = context.applicationContext
        return FossLabelVisionEngine(appContext)
    }

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
