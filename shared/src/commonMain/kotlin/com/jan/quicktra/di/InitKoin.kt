package com.jan.quicktra.di

import com.jan.quicktra.POSTHOG_PROJECT_TOKEN
import com.jan.quicktra.data.analytics.setUpPostHog
import com.jan.quicktra.domain.analytics.LaunchClock
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** Call exactly once per process, from the platform entry point. It is also what the launch clock counts from. */
fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    val launchClock = LaunchClock()
    val koin = startKoin {
        appDeclaration()
        modules(platformModule, dataModule, presentationModule, module { single { launchClock } })
    }.koin
    setUpPostHog(POSTHOG_PROJECT_TOKEN, context = koin.get(), sendsEvents = sendsEvents)
}
