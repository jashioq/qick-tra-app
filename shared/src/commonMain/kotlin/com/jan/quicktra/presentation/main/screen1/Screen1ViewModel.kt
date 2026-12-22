package com.jan.quicktra.presentation.main.screen1

import androidx.lifecycle.viewModelScope
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val BRIGHT_DURATION = 5.seconds

class Screen1ViewModel : BaseViewModel<Screen1State, Screen1Action>(Screen1State()) {

    private var timer: Job? = null

    override fun onAction(action: Screen1Action) {
        when (action) {
            is Screen1Action.PlateClicked -> brightenLight()
        }
    }

    private fun brightenLight() {
        // Another click starts the time over.
        timer?.cancel()
        _state.update { it.copy(isLightBright = true) }
        timer = viewModelScope.launch {
            delay(BRIGHT_DURATION)
            _state.update { it.copy(isLightBright = false) }
        }
    }
}
