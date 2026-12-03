package io.appfactory.labelray.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        val appContext = context.applicationContext
        return PlayGoogleAccountAuthRepository(appContext)
    }

    fun createLabelVisionEngine(
        @Suppress("UNUSED_PARAMETER") context: Context,
    ): LabelVisionEngine = PlayMlKitVisionEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
