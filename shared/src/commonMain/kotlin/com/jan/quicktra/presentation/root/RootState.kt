package com.jan.quicktra.presentation.root

sealed interface RootState {
    /** From top to bottom: one with a higher level slides in from below, one with a lower level from above. */
    val level: Int

    data object Loading : RootState {
        override val level = 0
    }

    data object Onboarding : RootState {
        override val level = 1
    }

    data object Main : RootState {
        override val level = 2
    }

    /**
     * Instead of everything else, until the user updates or puts it off.
     *
     * @param isForced whether there is no way around it but the App Store.
     * @param header null for the one that the app has itself, like [details].
     */
    data class Update(
        val isForced: Boolean,
        val header: String? = null,
        val details: String? = null,
    ) : RootState {
        override val level = 3
    }
}
