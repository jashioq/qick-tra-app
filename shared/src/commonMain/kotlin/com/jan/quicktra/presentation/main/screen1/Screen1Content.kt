package com.jan.quicktra.presentation.main.screen1

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import quicktra.shared.generated.resources.screen1_open_screen2
import quicktra.shared.generated.resources.screen1_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun Screen1Content(
    state: Screen1State,
    onAction: (Screen1Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.screen1_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            TextField(
                value = state.text,
                onValueChange = { onAction(Screen1Action.TextChanged(it)) },
                singleLine = true,
            )
            Button(onClick = { onAction(Screen1Action.OpenScreen2Clicked) }) {
                Text(stringResource(Res.string.screen1_open_screen2))
            }
        }
    }
}

@Preview
@Composable
private fun Screen1ContentPreview() {
    MaterialTheme {
        Screen1Content(state = Screen1State(text = "Hello"), onAction = {})
    }
}
