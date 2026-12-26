package com.jan.quicktra.di

import androidx.room3.Room
import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.database.DATABASE_FILE_NAME
import com.jan.quicktra.data.database.createDatabase
import com.jan.quicktra.data.datastore.DATA_STORE_FILE_NAME
import com.jan.quicktra.data.datastore.createDataStore
import com.posthog.kmp.PostHogContext
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val platformModule: Module = module {
    single { createDataStore { "${documentDirectoryPath()}/$DATA_STORE_FILE_NAME" } }
    single {
        createDatabase(
            Room.databaseBuilder<AppDatabase>(name = "${documentDirectoryPath()}/$DATABASE_FILE_NAME"),
        )
    }
    single { PostHogContext() }
    single<HttpClientEngine> { Darwin.create() }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectoryPath(): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(directory?.path) { "Document directory is not available" }
}
