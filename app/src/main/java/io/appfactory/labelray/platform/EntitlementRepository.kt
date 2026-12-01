package io.appfactory.labelray.platform

import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class BillingPlan(
    val id: String,
    val title: String,
    val priceLabel: String,
    val cadenceLabel: String,
    val highlightBadge: String?,
    val summary: String,
) {
    MONTHLY(
        id = "labelray_pro_monthly",
        title = "Monthly",
        priceLabel = "$2.49",
        cadenceLabel = "per month",
        highlightBadge = null,
        summary = "Flexible month-to-month access to all Pro label tools.",
    ),
    YEARLY(
        id = "labelray_pro_yearly",
        title = "Yearly",
        priceLabel = "$14.99",
        cadenceLabel = "per year",
        highlightBadge = "SAVE 50%",
        summary = "Best ongoing value for year-round grocery & skincare checks.",
    ),
    LIFETIME(
        id = "labelray_pro_lifetime",
        title = "Lifetime",
        priceLabel = "$29.99",
        cadenceLabel = "one-time",
        highlightBadge = "BEST VALUE",
        summary = "Unlock every Pro capability permanently with a single purchase.",
    ),
}

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun refreshEntitlements()

    suspend fun restorePurchases(): Result<AppTier>
}
