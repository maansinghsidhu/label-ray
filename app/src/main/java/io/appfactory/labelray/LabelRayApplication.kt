package io.appfactory.labelray

import android.app.Application

/**
 * Application subclass hosting the process-scoped [AppContainer] so Camera OCR engines,
 * Room database, and repository scopes survive Activity configuration changes intact.
 */
class LabelRayApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onTerminate() {
        runCatching { container.visionEngine.close() }
        super.onTerminate()
    }
}
