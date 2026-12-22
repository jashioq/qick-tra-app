package com.jan.quicktra.di

import com.jan.quicktra.data.repository.DataStoreOnboardingRepository
import com.jan.quicktra.domain.repository.OnboardingRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val dataModule = module {
    singleOf(::DataStoreOnboardingRepository) { bind<OnboardingRepository>() }
}
