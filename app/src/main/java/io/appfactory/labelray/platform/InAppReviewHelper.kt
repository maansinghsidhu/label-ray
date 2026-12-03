package io.appfactory.labelray.platform

import android.app.Activity

/**
 * Flavor-isolated entry point for triggering native in-app review prompts.
 */
interface InAppReviewHelper {
    fun requestReviewIfEligible(activity: Activity)
}
