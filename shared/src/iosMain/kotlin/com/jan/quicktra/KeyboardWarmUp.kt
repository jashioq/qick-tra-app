package com.jan.quicktra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UITextAutocorrectionType
import platform.UIKit.UITextField
import platform.UIKit.UIView

/**
 * Lets iOS load the keyboard while the app starts. It takes several 100 ms the first time, which
 * would otherwise freeze the animations when the user taps the first text field.
 *
 * The keyboard never shows, because it is gone again before the next frame.
 */
@Composable
internal fun KeyboardWarmUp() {
    val controller = LocalUIViewController.current
    LaunchedEffect(controller) {
        // Without a window there is no keyboard.
        while (controller.view.window == null) withFrameNanos {}
        val field = UITextField()
        field.autocorrectionType = UITextAutocorrectionType.UITextAutocorrectionTypeNo
        controller.view.addSubview(field)
        UIView.performWithoutAnimation {
            field.becomeFirstResponder()
            field.resignFirstResponder()
        }
        field.removeFromSuperview()
    }
}
