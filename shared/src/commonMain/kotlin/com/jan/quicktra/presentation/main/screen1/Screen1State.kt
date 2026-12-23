package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset

data class Screen1State(
    /** Center of the plate the light is on, as a fraction of the glass scene. Null: on its own way. */
    val litPlate: Offset? = null,
)
