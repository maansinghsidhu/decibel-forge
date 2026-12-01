package io.appfactory.decibelforge

import android.app.Application

class DecibelForgeApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
