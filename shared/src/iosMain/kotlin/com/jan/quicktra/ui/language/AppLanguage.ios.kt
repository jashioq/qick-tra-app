package com.jan.quicktra.ui.language

import platform.Foundation.NSUserDefaults

// iOS keeps it for this app only, also for the next start.
internal actual fun setAppLocale(languageCode: String) {
    NSUserDefaults.standardUserDefaults.setObject(listOf(languageCode), forKey = "AppleLanguages")
}
