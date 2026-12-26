package com.jan.quicktra.di

import com.jan.quicktra.isDebugBuild
import com.jan.quicktra.presentation.main.details.DetailsViewModel
import com.jan.quicktra.presentation.main.screen1.Screen1ViewModel
import com.jan.quicktra.presentation.main.screen2.Screen2ViewModel
import com.jan.quicktra.presentation.main.settings.SettingsViewModel
import com.jan.quicktra.presentation.main.worddetails.WordDetailsViewModel
import com.jan.quicktra.presentation.main.words.WordsViewModel
import com.jan.quicktra.presentation.onboarding.onboarding1.Onboarding1ViewModel
import com.jan.quicktra.presentation.onboarding.onboarding2.Onboarding2ViewModel
import com.jan.quicktra.presentation.root.RootViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val presentationModule = module {
    viewModelOf(::RootViewModel)
    viewModelOf(::Onboarding1ViewModel)
    viewModelOf(::Onboarding2ViewModel)
    viewModelOf(::Screen1ViewModel)
    viewModel { params -> DetailsViewModel(translationId = params.get(), repository = get()) }
    viewModelOf(::WordsViewModel)
    viewModel { SettingsViewModel(get(), get(), isDebugBuild = isDebugBuild) }
    viewModel { params -> WordDetailsViewModel(word = params.get(), repository = get()) }
    viewModel { params -> Screen2ViewModel(text = params.get()) }
}
