package com.jan.quicktra.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {

    @Serializable
    data object Onboarding1 : Route

    @Serializable
    data object Onboarding2 : Route

    /** Screen1, and to the left of it the words and the settings. */
    @Serializable
    data object Home : Route

    @Serializable
    data class Details(val translationId: Long) : Route

    @Serializable
    data class WordDetails(val word: String) : Route

    @Serializable
    data class Screen2(val text: String) : Route
}
