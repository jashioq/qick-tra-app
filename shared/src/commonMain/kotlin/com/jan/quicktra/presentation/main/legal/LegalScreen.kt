package com.jan.quicktra.presentation.main.legal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.dropUnlessResumed
import com.jan.quicktra.presentation.main.LIGHT_IN_CENTER
import com.jan.quicktra.ui.glass.LightTargetEffect
import com.jan.quicktra.ui.glass.TiltingLightEffect

/** Only shows what is the same for everyone, so it has no ViewModel. */
@Composable
fun LegalScreen(onBack: () -> Unit) {
    val goBack = dropUnlessResumed(block = onBack)
    var isLicensesOpen by rememberSaveable { mutableStateOf(false) }
    val licenses by produceState(emptyList<LicenseText>()) {
        value = OpenSourceLicense.entries.map { LicenseText(it.libraries, it.read()) }
    }

    LightTargetEffect(LIGHT_IN_CENTER)
    TiltingLightEffect()

    LegalContent(
        licenses = licenses,
        isLicensesOpen = isLicensesOpen,
        onLicensesClick = { isLicensesOpen = true },
        onLicensesDismiss = { isLicensesOpen = false },
        onBack = goBack,
    )
}
