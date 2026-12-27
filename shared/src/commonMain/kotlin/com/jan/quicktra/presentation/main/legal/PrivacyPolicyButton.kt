package com.jan.quicktra.presentation.main.legal

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import com.jan.quicktra.PRIVACY_POLICY_URL
import com.jan.quicktra.presentation.main.WideButton
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.legal_privacy_policy

/** Opens it in the browser. Nothing at all while there is no address. */
@Composable
internal fun PrivacyPolicyButton(url: String = PRIVACY_POLICY_URL) {
    if (url.isEmpty()) return
    val uriHandler = LocalUriHandler.current
    WideButton(stringResource(Res.string.legal_privacy_policy), onClick = { uriHandler.openUri(url) })
}
