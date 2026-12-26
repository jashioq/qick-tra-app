package com.jan.quicktra.di

import androidx.compose.ui.text.intl.Locale
import com.jan.quicktra.SENDS_EVENTS_OF_DEBUG_BUILDS
import com.jan.quicktra.data.analytics.DefaultAnalytics
import com.jan.quicktra.data.analytics.EventSender
import com.jan.quicktra.data.analytics.PostHogEventSender
import com.jan.quicktra.data.analytics.PrintingEventSender
import com.jan.quicktra.data.config.PostHogConfigSource
import com.jan.quicktra.data.config.RemoteConfigSource
import com.jan.quicktra.data.database.AppDatabase
import com.jan.quicktra.data.network.TranslationRemoteDataSource
import com.jan.quicktra.data.network.createHttpClient
import com.jan.quicktra.data.repository.DataStoreOnboardingRepository
import com.jan.quicktra.data.repository.DataStoreSettingsRepository
import com.jan.quicktra.data.repository.DefaultConfigRepository
import com.jan.quicktra.data.repository.DefaultTranslationRepository
import com.jan.quicktra.domain.analytics.Analytics
import com.jan.quicktra.domain.analytics.LaunchClock
import com.jan.quicktra.domain.analytics.ScreenTracker
import com.jan.quicktra.domain.model.Language
import com.jan.quicktra.domain.repository.ConfigRepository
import com.jan.quicktra.domain.repository.OnboardingRepository
import com.jan.quicktra.domain.repository.SettingsRepository
import com.jan.quicktra.domain.repository.TranslationRepository
import com.jan.quicktra.isDebugBuild
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val sendsEvents = SENDS_EVENTS_OF_DEBUG_BUILDS || !isDebugBuild

val dataModule = module {
    single { createHttpClient(engine = get()) }
    singleOf(::TranslationRemoteDataSource)
    single { get<AppDatabase>().translationDao() }

    singleOf(::DataStoreOnboardingRepository) { bind<OnboardingRepository>() }
    single<SettingsRepository> {
        DataStoreSettingsRepository(get(), phoneLanguage = Language.forPhone(Locale.current.language))
    }
    singleOf(::DefaultTranslationRepository) { bind<TranslationRepository>() }
    single<ConfigRepository> { DefaultConfigRepository(get(), get()) }
    single<RemoteConfigSource> { PostHogConfigSource() }

    single<EventSender> { if (sendsEvents) PostHogEventSender() else PrintingEventSender() }
    single<Analytics> {
        DefaultAnalytics(get(), get(), get(), scope = CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
    single { ScreenTracker(get()) }
}
