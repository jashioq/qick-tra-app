package com.jan.quicktra.domain.model

/** A language that the app can be in, and that it can translate into. */
enum class Language(
    /** ISO 639-1. It is stored and sent to the service, so it must not change. */
    val code: String,
) {
    English("en"),
    Polish("pl"),
    ;

    companion object {
        fun ofCode(code: String?): Language? = entries.find { it.code == code }

        /** What the app is in on a phone that is set to the language with this [code]. */
        fun forPhone(code: String): Language = ofCode(code) ?: English
    }
}
