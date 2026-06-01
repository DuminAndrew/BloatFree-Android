package app.bloatfree

import android.app.Application

/**
 * Application entry point.
 *
 * Kept intentionally tiny: Shizuku binder lifecycle listeners are registered in
 * [ShizukuManager], which is created lazily by the ViewModel. There is nothing
 * to initialize eagerly here, but having an [Application] subclass gives us a
 * stable place to wire up DI / logging later without touching the manifest.
 */
class BloatFreeApp : Application()
