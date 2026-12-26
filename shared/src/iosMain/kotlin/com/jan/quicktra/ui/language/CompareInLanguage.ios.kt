package com.jan.quicktra.ui.language

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSCaseInsensitiveSearch
import platform.Foundation.NSLocale
import platform.Foundation.NSMakeRange
import platform.Foundation.NSString
import platform.Foundation.compare
import platform.Foundation.create

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal actual fun compareInLanguage(a: String, b: String, languageCode: String): Int =
    NSString.create(string = a).compare(
        string = b,
        options = NSCaseInsensitiveSearch,
        range = NSMakeRange(0u, a.length.toULong()),
        locale = NSLocale(localeIdentifier = languageCode),
    ).toInt()
