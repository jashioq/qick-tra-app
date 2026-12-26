package com.jan.quicktra.presentation.main

import com.jan.quicktra.domain.model.Language
import org.jetbrains.compose.resources.StringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.language_arabic
import quicktra.shared.generated.resources.language_bengali
import quicktra.shared.generated.resources.language_bulgarian
import quicktra.shared.generated.resources.language_croatian
import quicktra.shared.generated.resources.language_czech
import quicktra.shared.generated.resources.language_danish
import quicktra.shared.generated.resources.language_dutch
import quicktra.shared.generated.resources.language_english
import quicktra.shared.generated.resources.language_estonian
import quicktra.shared.generated.resources.language_finnish
import quicktra.shared.generated.resources.language_french
import quicktra.shared.generated.resources.language_german
import quicktra.shared.generated.resources.language_greek
import quicktra.shared.generated.resources.language_hindi
import quicktra.shared.generated.resources.language_hungarian
import quicktra.shared.generated.resources.language_indonesian
import quicktra.shared.generated.resources.language_italian
import quicktra.shared.generated.resources.language_japanese
import quicktra.shared.generated.resources.language_korean
import quicktra.shared.generated.resources.language_latvian
import quicktra.shared.generated.resources.language_lithuanian
import quicktra.shared.generated.resources.language_malay
import quicktra.shared.generated.resources.language_mandarin
import quicktra.shared.generated.resources.language_norwegian
import quicktra.shared.generated.resources.language_persian
import quicktra.shared.generated.resources.language_polish
import quicktra.shared.generated.resources.language_portuguese
import quicktra.shared.generated.resources.language_romanian
import quicktra.shared.generated.resources.language_russian
import quicktra.shared.generated.resources.language_serbian
import quicktra.shared.generated.resources.language_slovak
import quicktra.shared.generated.resources.language_slovenian
import quicktra.shared.generated.resources.language_spanish
import quicktra.shared.generated.resources.language_swedish
import quicktra.shared.generated.resources.language_turkish
import quicktra.shared.generated.resources.language_vietnamese

/** What it is called in the language that the app is in. */
internal val Language.nameInAppLanguage: StringResource
    get() = when (this) {
        Language.Arabic -> Res.string.language_arabic
        Language.Bengali -> Res.string.language_bengali
        Language.Bulgarian -> Res.string.language_bulgarian
        Language.Croatian -> Res.string.language_croatian
        Language.Czech -> Res.string.language_czech
        Language.Danish -> Res.string.language_danish
        Language.Dutch -> Res.string.language_dutch
        Language.English -> Res.string.language_english
        Language.Estonian -> Res.string.language_estonian
        Language.Finnish -> Res.string.language_finnish
        Language.French -> Res.string.language_french
        Language.German -> Res.string.language_german
        Language.Greek -> Res.string.language_greek
        Language.Hindi -> Res.string.language_hindi
        Language.Hungarian -> Res.string.language_hungarian
        Language.Indonesian -> Res.string.language_indonesian
        Language.Italian -> Res.string.language_italian
        Language.Japanese -> Res.string.language_japanese
        Language.Korean -> Res.string.language_korean
        Language.Latvian -> Res.string.language_latvian
        Language.Lithuanian -> Res.string.language_lithuanian
        Language.Malay -> Res.string.language_malay
        Language.Mandarin -> Res.string.language_mandarin
        Language.Norwegian -> Res.string.language_norwegian
        Language.Persian -> Res.string.language_persian
        Language.Polish -> Res.string.language_polish
        Language.Portuguese -> Res.string.language_portuguese
        Language.Romanian -> Res.string.language_romanian
        Language.Russian -> Res.string.language_russian
        Language.Serbian -> Res.string.language_serbian
        Language.Slovak -> Res.string.language_slovak
        Language.Slovenian -> Res.string.language_slovenian
        Language.Spanish -> Res.string.language_spanish
        Language.Swedish -> Res.string.language_swedish
        Language.Turkish -> Res.string.language_turkish
        Language.Vietnamese -> Res.string.language_vietnamese
    }
