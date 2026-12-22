package com.jan.quicktra.presentation.main.screen1

sealed interface Screen1Action {
    data class TextChanged(val value: String) : Screen1Action
    data object OpenScreen2Clicked : Screen1Action
    data class ResultReceived(val value: String) : Screen1Action
}
