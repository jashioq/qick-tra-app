package com.jan.quicktra

import android.app.Application
import com.jan.quicktra.di.initKoin
import org.koin.android.ext.koin.androidContext

class QuickTraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@QuickTraApplication)
        }
    }
}
