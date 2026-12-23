package com.jan.quicktra.di

import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.createHttpClient
import com.jan.quicktra.data.repository.DataStoreOnboardingRepository
import com.jan.quicktra.data.repository.DefaultTranslationRepository
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.TranslationRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val dataModule = module {
    single { createHttpClient(engine = get()) }
    singleOf(::TranslationRemoteDataSource)
    single { get<AppDatabase>().translationDao() }

    singleOf(::DataStoreOnboardingRepository) { bind<OnboardingRepository>() }
    singleOf(::DefaultTranslationRepository) { bind<TranslationRepository>() }
}
