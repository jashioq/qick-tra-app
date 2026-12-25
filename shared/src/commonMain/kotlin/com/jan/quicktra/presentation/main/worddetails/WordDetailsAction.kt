package com.jan.quicktra.presentation.main.worddetails

sealed interface WordDetailsAction {
    data object BackClicked : WordDetailsAction
}
