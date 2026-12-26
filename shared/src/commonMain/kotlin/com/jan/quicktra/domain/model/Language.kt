package com.jan.quicktra.domain.model

/** A language that the app can translate into. A few of them it can also be in itself. */
enum class Language(
    /** ISO 639-1. It is stored and sent to the service, so it must not change. */
    val code: String,
    /** Whether the texts of the app are there in it. */
    val isAppLanguage: Boolean = false,
) {
    Arabic("ar"),
    Bengali("bn"),
    Bulgarian("bg"),
    Croatian("hr"),
    Czech("cs"),
    Danish("da"),
    Dutch("nl"),
    English("en", isAppLanguage = true),
    Estonian("et"),
    Finnish("fi"),
    French("fr"),
    German("de"),
    Greek("el"),
    Hindi("hi"),
    Hungarian("hu"),
    Indonesian("id"),
    Italian("it"),
    Japanese("ja"),
    Korean("ko"),
    Latvian("lv"),
    Lithuanian("lt"),
    Malay("ms"),
    Mandarin("zh"),
    Norwegian("nb"),
    Persian("fa"),
    Polish("pl", isAppLanguage = true),
    Portuguese("pt"),
    Romanian("ro"),
    Russian("ru"),
    Serbian("sr"),
    Slovak("sk"),
    Slovenian("sl"),
    Spanish("es"),
    Swedish("sv"),
    Turkish("tr"),
    Vietnamese("vi"),
    ;

    companion object {
        /** Those that the app itself can be in. */
        val appLanguages: List<Language> = entries.filter { it.isAppLanguage }

        fun ofCode(code: String?): Language? = entries.find { it.code == code }

        /** What the app is in on a phone that is set to the language with this [code]. */
        fun forPhone(code: String): Language = ofCode(code)?.takeIf { it.isAppLanguage } ?: English
    }
}
