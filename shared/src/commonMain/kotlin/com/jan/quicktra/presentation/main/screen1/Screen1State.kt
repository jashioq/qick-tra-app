package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset
import com.jan.quicktra.domain.model.Translation

data class Screen1State(
    val text: String = "",
    val isTranslating: Boolean = false,
    val error: Screen1Error? = null,
    /** Everything saved, newest first. */
    val translations: List<Translation> = emptyList(),
    /** Center of the plate the light is on, as a fraction of the glass scene. Null: on its own way. */
    val litPlate: Offset? = null,
) {
    val canTranslate: Boolean get() = text.isNotBlank() && !isTranslating
}

/** A type rather than a message: display strings are resolved in the content composable. */
enum class Screen1Error {
    TranslationFailed,
}
