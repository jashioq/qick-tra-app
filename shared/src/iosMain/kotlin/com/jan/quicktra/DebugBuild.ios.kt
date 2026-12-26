package com.jan.quicktra

import kotlin.experimental.ExperimentalNativeApi

// Xcode builds the shared framework in the same configuration as the app.
@OptIn(ExperimentalNativeApi::class)
internal actual val isDebugBuild: Boolean get() = Platform.isDebugBinary
