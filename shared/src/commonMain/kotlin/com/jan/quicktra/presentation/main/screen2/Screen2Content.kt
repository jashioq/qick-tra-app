package com.jan.quicktra.presentation.main.screen2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import quicktra.shared.generated.resources.Res
import quicktra.shared.generated.resources.screen2_received
import org.jetbrains.compose.resources.stringResource

@Composable
fun Screen2Content(
    state: Screen2State,
    onAction: (Screen2Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(Res.string.screen2_received, state.receivedText))
            TextField(
                value = state.text,
                onValueChange = { onAction(Screen2Action.TextChanged(it)) },
                singleLine = true,
            )
        }
    }
}

@Preview
@Composable
private fun Screen2ContentPreview() {
    MaterialTheme {
        Screen2Content(
            state = Screen2State(receivedText = "Hello", text = "Hello"),
            onAction = {},
        )
    }
}
