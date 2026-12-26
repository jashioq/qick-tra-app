package com.jan.quicktra.domain.analytics

import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.model.TranslatedWord
import com.jan.quicktra.domain.model.Translation
import kotlin.time.Duration

/**
 * Every event of the app. [name] and the keys of [properties] are what PostHog stores, so a changed one
 * starts from zero there. All durations are in milliseconds.
 *
 * A phrase comes with two texts: `requested_phrase` is what the user typed, and `phrase` is how the service
 * understood it. `translation_id` is its id in the database, which is only unique on one phone.
 */
sealed interface AnalyticsEvent {
    val name: String

    /** Strings, numbers, booleans, and lists and maps of them. Null is left out. */
    val properties: Map<String, Any?>

    /** @param timeSpent on the onboarding, until the click that finished it. */
    data class OnboardingFinished(
        val language: Language,
        val preselectedLanguage: Language?,
        val timeSpent: Duration,
        val clicks: List<LanguageClick>,
    ) : AnalyticsEvent {
        override val name = "onboarding_finished"
        override val properties = mapOf(
            "translation_language" to language.code,
            "preselected_language" to preselectedLanguage?.code,
            "time_spent_ms" to timeSpent.inWholeMilliseconds,
            "language_clicks" to clicks.map {
                mapOf("language" to it.language.code, "since_launch_ms" to it.sinceLaunch.inWholeMilliseconds)
            },
        )
    }

    data class LanguageClick(val language: Language, val sinceLaunch: Duration)

    /** @param requestId is also in the event of the result or the error. */
    data class TranslationRequested(
        val requestId: String,
        val requestedPhrase: String,
        val targetLanguage: String,
    ) : AnalyticsEvent {
        override val name = "translation_requested"
        override val properties = mapOf(
            "request_id" to requestId,
            "requested_phrase" to requestedPhrase,
            "target_language" to targetLanguage,
        )
    }

    /**
     * @param apiTime until the service answered.
     * @param totalTime of the whole call, with the time that a fast answer is held back.
     */
    data class TranslationResult(
        val requestId: String,
        val translation: Translation,
        val apiTime: Duration,
        val totalTime: Duration,
    ) : AnalyticsEvent {
        override val name = "translation_result"
        override val properties = translation.details() + mapOf(
            "request_id" to requestId,
            "api_time_ms" to apiTime.inWholeMilliseconds,
            "total_time_ms" to totalTime.inWholeMilliseconds,
        )
    }

    /** @param details what else is known, such as the id of the request that failed. */
    data class Error(
        val action: FailedAction,
        val type: ErrorType,
        val cause: Throwable,
        val details: Map<String, Any?> = emptyMap(),
    ) : AnalyticsEvent {
        override val name = "error"
        override val properties = details + mapOf(
            "action" to action.id,
            "error_type" to type.id,
            "error_class" to cause::class.simpleName,
            "error_message" to cause.message,
        )
    }

    /** @param setting such as `app_language`. */
    data class SettingChanged(
        val setting: String,
        val oldValue: String,
        val newValue: String,
    ) : AnalyticsEvent {
        override val name = "setting_changed"
        override val properties = mapOf("setting" to setting, "old_value" to oldValue, "new_value" to newValue)
    }

    data class TranslationDeleted(val translation: Translation) : AnalyticsEvent {
        override val name = "translation_deleted"
        override val properties = translation.details()
    }

    data class PhraseClicked(val translation: Translation) : AnalyticsEvent {
        override val name = "phrase_clicked"
        override val properties = translation.details()
    }

    /** @param source the phrase that the word is from. The newest one, if there are several. */
    data class WordClicked(val word: TranslatedWord, val source: Translation?) : AnalyticsEvent {
        override val name = "word_clicked"
        override val properties = word.details() + mapOf(
            "translation_id" to source?.id,
            "requested_phrase" to source?.sourceText,
            "phrase" to source?.phrase,
            "translation" to source?.translation,
            "target_language" to source?.targetLanguage,
        )
    }

    /** @param isReturn whether it was already there before the app went to the background. */
    data class ScreenViewed(val screen: Screen, val isReturn: Boolean) : AnalyticsEvent {
        override val name = "screen_viewed"
        override val properties = screen.details() + mapOf("is_return" to isReturn)
    }

    /**
     * @param timeSpent since the last [ScreenViewed].
     * @param isBackground whether the whole app was left, and not only the screen.
     */
    data class ScreenLeft(
        val screen: Screen,
        val timeSpent: Duration,
        val isBackground: Boolean,
    ) : AnalyticsEvent {
        override val name = "screen_left"
        override val properties = screen.details() + mapOf(
            "time_spent_ms" to timeSpent.inWholeMilliseconds,
            "is_background" to isBackground,
        )
    }

    /** One that only exists in Swift. */
    data class FromSwift(
        override val name: String,
        override val properties: Map<String, Any?>,
    ) : AnalyticsEvent
}

enum class ErrorType(val id: String) {
    /** The service can't be reached, usually because the phone is offline. */
    Network("network"),
    Timeout("timeout"),

    /** The service answered with an error. */
    Service("service"),

    /** The service answered with something that the app can't read. */
    BadResponse("bad_response"),
    Storage("storage"),
    Unknown("unknown"),
}

enum class FailedAction(val id: String) {
    Translate("translate"),
    DeleteTranslation("delete_translation"),
    FinishOnboarding("finish_onboarding"),
    ChangeSetting("change_setting"),
}

private fun Translation.details(): Map<String, Any?> = mapOf(
    "translation_id" to id,
    "requested_phrase" to sourceText,
    "target_language" to targetLanguage,
    "phrase" to phrase,
    "translation" to translation,
    "words" to words.map { it.details() },
    "explanation" to explanation,
    "created_at" to createdAt.toString(),
)

private fun TranslatedWord.details(): Map<String, Any?> = mapOf(
    "word" to word,
    "reading" to reading,
    "meaning" to meaning,
    "explanation" to explanation,
)

private fun Screen.details(): Map<String, Any?> = mapOf("screen" to id)
