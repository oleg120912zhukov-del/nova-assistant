package app.nova.ui.agent

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nova.core.agent.AgentResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    viewModel: AgentViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var phrase by remember { mutableStateOf("") }

    val examples = listOf(
        "сделай сам найди на ютубе котики",
        "открой настройки wi-fi",
        "найди на карте Красная площадь",
        "открой приложение телеграм",
        "погугли курс доллара"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Сделай сам") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Команда «сделай сам» выполняет действия в приложениях. Пароли и карты Nova никогда не вводит.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = phrase,
                onValueChange = { phrase = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("сделай сам найди на ютубе …") },
                singleLine = true,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            viewModel.execute(phrase)
                            phrase = ""
                        },
                        enabled = phrase.isNotBlank() && !uiState.isRunning
                    ) {
                        if (uiState.isRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = "Выполнить")
                        }
                    }
                }
            )

            Text("Примеры", style = MaterialTheme.typography.titleSmall)
            examples.forEach { example ->
                AssistChip(
                    onClick = { phrase = example },
                    label = { Text(example, style = MaterialTheme.typography.labelSmall) }
                )
            }

            uiState.lastResult?.let { result ->
                ResultCard(result)
            }

            if (uiState.history.isNotEmpty()) {
                Text("История", style = MaterialTheme.typography.titleSmall)
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(uiState.history) { item ->
                        ResultCard(item, compact = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(result: AgentResult, compact: Boolean = false) {
    val containerColor = when {
        result.blockedBySafety -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        result.success -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 16.dp)) {
            Text(
                text = result.message,
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
            )
            if (result.blockedBySafety) {
                Text(
                    text = "Заблокировано защитой",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}