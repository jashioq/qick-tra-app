package com.jan.quicktra.presentation.main.legal

import org.jetbrains.compose.resources.ExperimentalResourceApi
import quicktra.shared.generated.resources.Res

/**
 * What the app is built with, and the license that has to come with it. Add new dependencies here.
 *
 * @param file in `composeResources/files/licenses`.
 */
internal enum class OpenSourceLicense(val libraries: String, private val file: String) {
    Apache(
        "Kotlin, Compose Multiplatform, Skiko, AndroidX (DataStore, Lifecycle, Navigation, Room, SQLite), Ktor, " +
            "Koin, Okio, Stately, kotlinx libraries, protobuf-c",
        "apache-2.0.txt",
    ),
    PostHog("PostHog", "posthog.txt"),
    PlCrashReporter("PLCrashReporter", "plcrashreporter.txt"),
    Skia("Skia", "skia.txt"),
    Icu("ICU", "icu.txt"),
    HarfBuzz("HarfBuzz", "harfbuzz.txt"),
    LibWebP("libwebp", "libwebp.txt"),
    ;

    /** Its paragraphs, each without the line breaks of the file. */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun read(): List<String> = paragraphs(Res.readBytes("files/licenses/$file").decodeToString())
}

internal fun paragraphs(text: String): List<String> =
    text.split(Regex("\\n\\s*\\n")).map { it.trim().replace(Regex("\\s+"), " ") }.filter { it.isNotEmpty() }
