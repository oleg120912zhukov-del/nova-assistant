package app.nova.ui.character

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nova.core.character.AnswerStyle
import app.nova.core.character.CharacterSettings
import app.nova.core.character.CharacterSettingsStore
import app.nova.core.character.Personality
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CharacterViewModel(
    private val store: CharacterSettingsStore
) : ViewModel() {
    val settings = store.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), CharacterSettings()
    )

    fun setName(name: String) = viewModelScope.launch { store.setName(name) }
    fun setPersonality(p: Personality) = viewModelScope.launch { store.setPersonality(p) }
    fun setStyle(s: AnswerStyle) = viewModelScope.launch { store.setAnswerStyle(s) }
    fun setThreshold(v: Float) = viewModelScope.launch { store.setConfidenceThreshold(v) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterScreen(
    viewModel: CharacterViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    var nameInput by remember(settings.name) { mutableStateOf(settings.name) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Характер и ответы") },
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
            // Имя
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Имя ассистента") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(
                onClick = { viewModel.setName(nameInput) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сохранить имя")
            }

            // Личность
            Text("Личность", style = MaterialTheme.typography.titleMedium)
            Personality.entries.forEach { p ->
                FilterChip(
                    selected = settings.personality == p,
                    onClick = { viewModel.setPersonality(p) },
                    label = { Text(p.label) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Стиль ответа
            Text("Скорость и качество", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnswerStyle.entries.forEach { s ->
                    FilterChip(
                        selected = settings.answerStyle == s,
                        onClick = { viewModel.setStyle(s) },
                        label = { Text(s.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Порог уверенности
            Text(
                "Порог уверенности: ${"%.2f".format(settings.confidenceThreshold)}",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = settings.confidenceThreshold,
                onValueChange = { viewModel.setThreshold(it) },
                valueRange = 0.3f..0.95f
            )

            Text(
                text = "System prompt:\n${settings.buildSystemPrompt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}