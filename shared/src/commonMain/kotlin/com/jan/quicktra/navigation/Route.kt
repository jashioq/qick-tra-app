package com.jan.quicktra.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {

    @Serializable
    data object Onboarding1 : Route

    @Serializable
    data object Onboarding2 : Route

    @Serializable
    data object Screen1 : Route

    @Serializable
    data class Details(val translationId: Long) : Route

    @Serializable
    data class Screen2(val text: String) : Route
}
