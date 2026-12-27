package com.jan.quicktra

/**
 * The PostHog project token, which starts with `phc_`. It is not a secret: every copy of the app has it.
 * A personal API key, which starts with `phx_`, must never be in the app. While this is empty, nothing is
 * sent and the config keeps its defaults.
 */
internal const val POSTHOG_PROJECT_TOKEN = "phc_sPSzv6EEBqt6tXCHjQRnLadJnssznFCtTASXsnchby6C"

/** The app's Apple ID, a number from App Store Connect. The update screen can't open the App Store without it. */
internal const val APP_STORE_ID = ""

/** Events of debug builds are printed instead of sent, unless this is true. For trying out PostHog. */
internal const val SENDS_EVENTS_OF_DEBUG_BUILDS = true

/** `docs/privacy-policy.md`, hosted by the repository `policy-host`. App Store Connect needs the same address. */
internal const val PRIVACY_POLICY_URL = "https://jashioq.github.io/policy-host/"
