package com.jan.quicktra.presentation.onboarding.onboarding1

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.onboarding1_start
import quicktra.shared.generated.resources.onboarding1_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun Onboarding1Content(
    state: Onboarding1State,
    onAction: (Onboarding1Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.onboarding1_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Button(onClick = { onAction(Onboarding1Action.StartClicked) }) {
                Text(stringResource(Res.string.onboarding1_start))
            }
        }
    }
}

@Preview
@Composable
private fun Onboarding1ContentPreview() {
    MaterialTheme {
        Onboarding1Content(state = Onboarding1State, onAction = {})
    }
}
