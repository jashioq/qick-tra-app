package com.jan.quicktra.ui.language

import android.os.LocaleList

internal actual fun setAppLocale(languageCode: String) =
    LocaleList.setDefault(LocaleList.forLanguageTags(languageCode))
