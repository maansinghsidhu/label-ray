package io.appfactory.labelray.platform

import android.app.Activity

class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(
        @Suppress("UNUSED_PARAMETER") activity: Activity,
    ) {
        // Intentional no-op in FOSS flavor (zero Google Play Services dependencies).
    }
}
