package com.jan.quicktra.presentation.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import com.jan.quicktra.APP_STORE_ID
import com.jan.quicktra.domain.analytics.Screen
import com.jan.quicktra.navigation.TrackScreen
import com.jan.quicktra.presentation.main.LIGHT_IN_CENTER
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.TiltingLightEffect
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.update_text
import quicktra.shared.generated.resources.update_title

/**
 * Asks to update the app. Has no state, so it has no ViewModel either.
 *
 * @param header null for the usual one, like [details].
 * @param onPutOff null if the update is forced.
 */
@Composable
fun UpdateScreen(header: String?, details: String?, onPutOff: (() -> Unit)?) {
    val uriHandler = LocalUriHandler.current

    TrackScreen(if (onPutOff == null) Screen.UpdateRequired else Screen.UpdateAvailable)
    LightTargetEffect(LIGHT_IN_CENTER)
    TiltingLightEffect()

    UpdateContent(
        header = header ?: stringResource(Res.string.update_title),
        details = details ?: stringResource(Res.string.update_text),
        onUpdateClick = { uriHandler.openUri("https://apps.apple.com/app/id$APP_STORE_ID") },
        onLaterClick = onPutOff,
    )
}
