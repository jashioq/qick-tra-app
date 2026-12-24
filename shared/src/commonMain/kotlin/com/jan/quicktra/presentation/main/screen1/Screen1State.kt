package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset
import com.jan.quicktra.domain.model.Translation

data class Screen1State(
    val text: String = "",
    val isTranslating: Boolean = false,
    val error: Screen1Error? = null,
    /** Everything saved, newest first. Stays as it is while translating. */
    val translations: List<Translation> = emptyList(),
    /** The translation that has just arrived and is still being revealed. */
    val newTranslationId: Long? = null,
    /** Center of the plate the light is on, as a fraction of the glass scene. Null: on its own way. */
    val litPlate: Offset? = null,
) {
    /** From the click until the new translation is revealed. */
    val isBusy: Boolean get() = isTranslating || newTranslationId != null
    val canTranslate: Boolean get() = text.isNotBlank() && !isBusy
}

/** A type rather than a message: display strings are resolved in the content composable. */
enum class Screen1Error {
    TranslationFailed,
}
