package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset

sealed interface Screen1Action {
    data class TextChanged(val value: String) : Screen1Action

    /** [center] is the clicked plate's, as a fraction of the glass scene. */
    data class TranslateClicked(val center: Offset) : Screen1Action

    /** The new translation has been fully revealed. */
    data object NewTranslationShown : Screen1Action
}
