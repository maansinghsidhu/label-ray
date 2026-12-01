package io.appfactory.labelray.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        return PlayGoogleAccountAuthRepository(context.applicationContext)
    }

    fun createLabelVisionEngine(
        @Suppress("UNUSED_PARAMETER") context: Context,
    ): LabelVisionEngine = PlayMlKitVisionEngine()
}
