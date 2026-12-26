package com.jan.quicktra

import platform.Foundation.NSBundle

// MARKETING_VERSION in Config.xcconfig.
internal actual val appVersion: String
    get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
