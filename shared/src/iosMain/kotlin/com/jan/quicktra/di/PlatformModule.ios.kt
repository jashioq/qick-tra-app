package com.jan.quicktra.di

import com.jan.quicktra.data.datastore.DATA_STORE_FILE_NAME
import com.jan.quicktra.data.datastore.createDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val platformModule: Module = module {
    single { createDataStore { "${documentDirectoryPath()}/$DATA_STORE_FILE_NAME" } }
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
