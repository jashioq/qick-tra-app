package com.jan.quicktra.presentation.main

import com.jan.quicktra.presentation.MainDispatcherTest
import com.jan.quicktra.presentation.main.settings.SettingsAction
import com.jan.quicktra.presentation.main.settings.SettingsState
import com.jan.quicktra.presentation.main.settings.SettingsViewModel
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsViewModelTest : MainDispatcherTest() {

    private val viewModel = SettingsViewModel()

    @Test
    fun theSheetIsClosedAtFirst() {
        assertEquals(SettingsState(isSheetOpen = false), viewModel.state.value)
    }

    @Test
    fun theSheetOpensAndCloses() {
        viewModel.onAction(SettingsAction.ShowSheetClicked)
        assertEquals(SettingsState(isSheetOpen = true), viewModel.state.value)

        viewModel.onAction(SettingsAction.SheetDismissed)
        assertEquals(SettingsState(isSheetOpen = false), viewModel.state.value)
    }
}
