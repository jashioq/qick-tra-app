package com.jan.quicktra

import androidx.compose.ui.window.ComposeUIViewController
import com.jan.quicktra.di.initKoin

/** Called once from `iOSApp.init` in Swift, which cannot use Kotlin default arguments. */
fun setUpKoin() {
    initKoin()
}

fun MainViewController() = ComposeUIViewController {
    KeyboardWarmUp()
    ProvideFrameOnScreen { App() }
}
