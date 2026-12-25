package com.jan.quicktra.di

import androidx.compose.ui.text.intl.Locale
import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.createHttpClient
import com.jan.quicktra.data.repository.DataStoreOnboardingRepository
import com.jan.quicktra.data.repository.DataStoreSettingsRepository
import com.jan.quicktra.data.repository.DefaultTranslationRepository
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.domain.repository.TranslationRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val dataModule = module {
    single { createHttpClient(engine = get()) }
    singleOf(::TranslationRemoteDataSource)
    single { get<AppDatabase>().translationDao() }

    singleOf(::DataStoreOnboardingRepository) { bind<OnboardingRepository>() }
    single<SettingsRepository> {
        DataStoreSettingsRepository(get(), phoneLanguage = Language.forPhone(Locale.current.language))
    }
    singleOf(::DefaultTranslationRepository) { bind<TranslationRepository>() }
}
