package com.jan.quicktra.presentation.main.details

import com.jan.quicktra.domain.model.Translation

data class DetailsState(
    /** Null until it has been read. Stays after it has been deleted, while the screen slides away. */
    val translation: Translation? = null,
    val isDeleting: Boolean = false,
    val error: DetailsError? = null,
    val navigation: DetailsNavigation? = null,
)

/** A type rather than a message: display strings are resolved in the content composable. */
enum class DetailsError {
    DeleteFailed,
}

sealed interface DetailsNavigation {
    data object Back : DetailsNavigation
}
