package com.jan.quicktra.di

import com.jan.quicktra.data.datastore.DATA_STORE_FILE_NAME
import com.jan.quicktra.data.datastore.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single {
        val context = androidContext()
        createDataStore { context.filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath }
    }
}
