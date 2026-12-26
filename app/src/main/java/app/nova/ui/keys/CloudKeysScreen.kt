package app.nova.ui.keys

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.nova.core.keys.CloudProvider
import app.nova.core.keys.KeyStatus
import app.nova.core.keys.ProviderKeyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudKeysScreen(
    viewModel: CloudKeysViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Облачные ключи") },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Как в исходном JARVIS: Groq → Gemini → GigaChat. " +
                    "Grok (xAI): карточка «Grok / OpenAI-совместимый», ключ xai-… " +
                    "Ключ сохраняется сразу; проверка — дополнительная.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            uiState.states.forEach { state ->
                ProviderKeyCard(
                    state = state,
                    isValidating = uiState.isValidating == state.provider,
                    onSave = { key, base, model ->
                        viewModel.saveKey(state.provider, key, base, model)
                    },
                    onRemove = { viewModel.removeKey(state.provider) },
                    onOpenDocs = { uriHandler.openUri(state.provider.docsUrl) }
                )
            }

            uiState.message?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ProviderKeyCard(
    state: ProviderKeyState,
    isValidating: Boolean,
    onSave: (key: String, baseUrl: String?, model: String?) -> Unit,
    onRemove: () -> Unit,
    onOpenDocs: () -> Unit
) {
    var input by remember(state.provider) { mutableStateOf("") }
    var baseUrl by remember(state.provider) {
        mutableStateOf(state.baseUrl ?: state.provider.defaultBaseUrl.orEmpty())
    }
    var model by remember(state.provider) {
        mutableStateOf(state.model ?: state.provider.defaultModel.orEmpty())
    }
    var showKey by remember { mutableStateOf(false) }
    val isCompat = state.provider == CloudProvider.OPENAI_COMPAT ||
        state.provider == CloudProvider.GROQ

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Key, contentDescription = null)
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.provider.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        state.provider.role,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = state.status, isValidating = isValidating)
            }

            if (state.status != KeyStatus.NONE && state.maskedKey != null) {
                Text(
                    "Текущий: ${state.maskedKey}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("API-ключ") },
                placeholder = {
                    Text(
                        if (state.provider.keyPrefixHint.isNotEmpty())
                            state.provider.keyPrefixHint
                        else "ключ / Authorization key"
                    )
                },
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                trailingIcon = {
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(if (showKey) "Скрыть" else "Показать")
                    }
                }
            )

            if (isCompat) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Base URL") },
                    placeholder = { Text("https://api.x.ai/v1") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Model") },
                    placeholder = { Text("grok-3") },
                    singleLine = true
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        onSave(
                            input,
                            baseUrl.takeIf { it.isNotBlank() },
                            model.takeIf { it.isNotBlank() }
                        )
                    },
                    enabled = input.isNotBlank() && !isValidating,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isValidating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Сохранить")
                }
                if (state.status != KeyStatus.NONE) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить")
                    }
                }
            }

            TextButton(onClick = onOpenDocs) {
                Text("Как получить ключ →")
            }
        }
    }
}

@Composable
private fun StatusBadge(status: KeyStatus, isValidating: Boolean) {
    val (text, color) = when {
        isValidating -> "Проверка…" to MaterialTheme.colorScheme.primary
        status == KeyStatus.VALIDATED -> "OK" to MaterialTheme.colorScheme.primary
        status == KeyStatus.SAVED -> "Сохранён" to MaterialTheme.colorScheme.tertiary
        status == KeyStatus.INVALID -> "Ошибка" to MaterialTheme.colorScheme.error
        else -> "Нет" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    AssistChip(
        onClick = {},
        label = { Text(text) },
        leadingIcon = {
            when {
                isValidating -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                status == KeyStatus.VALIDATED -> Icon(Icons.Default.CheckCircle, null, Modifier.size(16.dp))
                status == KeyStatus.INVALID -> Icon(Icons.Default.Warning, null, Modifier.size(16.dp))
                else -> null
            }
        },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = color,
            leadingIconContentColor = color
        )
    )
}
