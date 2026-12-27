package com.jan.quicktra.presentation.main.legal

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jan.quicktra.presentation.main.DetailsLayout
import com.jan.quicktra.presentation.main.DetailsPlate
import com.jan.quicktra.presentation.main.WideButton
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassListSheet
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.rememberLightState
import org.jetbrains.compose.resources.stringResource
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.legal_analytics_text
import quicktra.shared.generated.resources.legal_analytics_title
import quicktra.shared.generated.resources.legal_licenses
import quicktra.shared.generated.resources.legal_translation_text
import quicktra.shared.generated.resources.legal_translation_title

/** @param paragraphs of the license of the [libraries]. */
data class LicenseText(val libraries: String, val paragraphs: List<String>)

/** Which services get what, the privacy policy, and the licenses of what the app is built with. */
@Composable
fun LegalContent(
    licenses: List<LicenseText>,
    isLicensesOpen: Boolean,
    onLicensesClick: () -> Unit,
    onLicensesDismiss: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DetailsLayout(onBack = onBack, modifier = modifier) {
        DetailsPlate(stringResource(Res.string.legal_translation_title), fontSize = 24.sp)
        DetailsPlate(stringResource(Res.string.legal_translation_text), fontSize = 18.sp)
        DetailsPlate(stringResource(Res.string.legal_analytics_title), fontSize = 24.sp)
        DetailsPlate(stringResource(Res.string.legal_analytics_text), fontSize = 18.sp)
        PrivacyPolicyButton()
        WideButton(stringResource(Res.string.legal_licenses), onLicensesClick)
    }

    GlassListSheet(isOpen = isLicensesOpen, onDismiss = onLicensesDismiss) {
        licenses.forEach { license ->
            item { DetailsPlate(license.libraries, fontSize = 20.sp) }
            items(license.paragraphs) { DetailsPlate(it, fontSize = 14.sp) }
        }
    }
}

@Preview
@Composable
private fun LegalContentPreview() {
    MaterialTheme {
        GlassScene(rememberLightState()) {
            FrostedBackground()
            LegalContent(emptyList(), isLicensesOpen = false, onLicensesClick = {}, onLicensesDismiss = {}, onBack = {})
        }
    }
}
