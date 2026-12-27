package io.appfactory.decibelforge.platform

import android.content.Context

object EntitlementFactory {
    fun create(context: Context): EntitlementRepository = LocalPreviewEntitlementRepository(context.applicationContext)
}
