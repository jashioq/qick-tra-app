package com.jan.quicktra.presentation.main.details

sealed interface DetailsAction {
    data object BackClicked : DetailsAction

    data object DeleteClicked : DetailsAction

    data object DeleteConfirmed : DetailsAction

    data object DeleteDismissed : DetailsAction

    data object NavigationHandled : DetailsAction
}
