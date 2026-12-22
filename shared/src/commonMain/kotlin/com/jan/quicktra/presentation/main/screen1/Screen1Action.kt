package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset

sealed interface Screen1Action {
    /** [center] is the clicked plate's, as a fraction of the glass scene. */
    data class PlateClicked(val center: Offset) : Screen1Action
}
