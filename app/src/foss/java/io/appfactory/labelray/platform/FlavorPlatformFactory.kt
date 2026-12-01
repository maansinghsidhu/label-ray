package io.appfactory.labelray.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        return FossLocalAccountRepository(context.applicationContext)
    }

    fun createLabelVisionEngine(context: Context): LabelVisionEngine {
        return FossLabelVisionEngine(context.applicationContext)
    }
}
