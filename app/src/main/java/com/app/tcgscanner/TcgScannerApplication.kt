package com.app.tcgscanner

import android.app.Application
import com.app.tcgscanner.core.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class TcgScannerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@TcgScannerApplication)
            modules(appModules)
        }
    }
}
