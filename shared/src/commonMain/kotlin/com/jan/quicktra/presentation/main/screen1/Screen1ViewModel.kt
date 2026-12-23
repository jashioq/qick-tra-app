package com.jan.quicktra.presentation.main.screen1

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.viewModelScope
import com.jan.quicktra.presentation.base.BaseViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val LIT_DURATION = 5.seconds

class Screen1ViewModel : BaseViewModel<Screen1State, Screen1Action>(Screen1State()) {

    private var timer: Job? = null

    override fun onAction(action: Screen1Action) {
        when (action) {
            is Screen1Action.PlateClicked -> lightUp(action.center)
        }
    }

    private fun lightUp(plate: Offset) {
        // Another click starts the time over.
        timer?.cancel()
        _state.update { it.copy(litPlate = plate) }
        timer = viewModelScope.launch {
            delay(LIT_DURATION)
            _state.update { it.copy(litPlate = null) }
        }
    }
}
