package io.appfactory.labelray

import android.content.Context
import io.appfactory.labelray.data.catalog.IngredientCatalogRepository
import io.appfactory.labelray.data.catalog.SeededIngredientCatalogRepository
import io.appfactory.labelray.data.local.LabelRayDatabase
import io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.domain.session.ActiveLabelSession
import io.appfactory.labelray.platform.AccountAuthRepository
import io.appfactory.labelray.platform.AppLocaleManager
import io.appfactory.labelray.platform.EntitlementRepository
import io.appfactory.labelray.platform.FlavorPlatformFactory
import io.appfactory.labelray.platform.InAppReviewHelper
import io.appfactory.labelray.platform.LabelVisionEngine
import io.appfactory.labelray.platform.LocalPreviewEntitlementRepository

/**
 * Lightweight manual dependency-injection container scoped to the application lifecycle.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val applicationContext: Context
        get() = appContext

    fun localizedContext(): Context = AppLocaleManager.localizedContext(appContext)

    val database: LabelRayDatabase by lazy { LabelRayDatabase.getInstance(appContext) }
    val catalogRepository: IngredientCatalogRepository by lazy {
        SeededIngredientCatalogRepository(appContext, database)
    }
    val profileRepository: FamilyProfileRepository by lazy {
        FamilyProfileRepository(database.familyProfileDao())
    }
    val scanHistoryRepository: ScanHistoryRepository by lazy {
        ScanHistoryRepository(
            scanDao = database.savedScanDao(),
            barcodeDao = database.barcodeMemoryDao(),
        )
    }
    val preferencesRepository: LabelRayPreferencesRepository by lazy {
        LabelRayPreferencesRepository(appContext)
    }
    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        FlavorPlatformFactory.createAccountAuthRepository(appContext)
    }
    val visionEngine: LabelVisionEngine by lazy {
        FlavorPlatformFactory.createLabelVisionEngine(appContext)
    }
    val inAppReviewHelper: InAppReviewHelper by lazy {
        FlavorPlatformFactory.createInAppReviewHelper()
    }
    val activeSession: ActiveLabelSession by lazy { ActiveLabelSession() }

    companion object {
        @Volatile
        private var fallbackContextRef: java.lang.ref.WeakReference<Context>? = null

        @Volatile
        private var fallbackContainer: AppContainer? = null

        fun from(context: Context): AppContainer {
            val appContext = context.applicationContext
            return if (appContext is LabelRayApplication) {
                appContext.container
            } else {
                val cached = fallbackContainer
                if (cached != null && fallbackContextRef?.get() === appContext) {
                    cached
                } else {
                    synchronized(this) {
                        val again = fallbackContainer
                        if (again != null && fallbackContextRef?.get() === appContext) {
                            again
                        } else {
                            AppContainer(appContext).also {
                                fallbackContextRef = java.lang.ref.WeakReference(appContext)
                                fallbackContainer = it
                            }
                        }
                    }
                }
            }
        }
    }
}
