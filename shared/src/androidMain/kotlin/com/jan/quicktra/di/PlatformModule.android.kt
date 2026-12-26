package com.jan.quicktra.di

import androidx.room3.Room
import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.database.DATABASE_FILE_NAME
import com.jan.quicktra.data.database.createDatabase
import com.jan.quicktra.data.datastore.DATA_STORE_FILE_NAME
import com.jan.quicktra.data.datastore.createDataStore
import com.posthog.kmp.PostHogContext
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single {
        val context = androidContext()
        createDataStore { context.filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath }
    }
    single {
        val context = androidContext()
        createDatabase(
            Room.databaseBuilder<AppDatabase>(
                context = context,
                name = context.getDatabasePath(DATABASE_FILE_NAME).absolutePath,
            ),
        )
    }
    single { PostHogContext(androidApplication()) }
    single<HttpClientEngine> { OkHttp.create() }
}
