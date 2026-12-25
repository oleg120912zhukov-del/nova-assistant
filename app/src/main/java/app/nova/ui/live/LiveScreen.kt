package app.nova.ui.live

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nova.core.live.LiveMessage
import app.nova.core.live.LiveSession
import app.nova.core.live.LiveState
import app.nova.core.llm.DialogueEngine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LiveViewModel(
    private val session: LiveSession,
    private val dialogue: DialogueEngine
) : ViewModel() {
    val state = session.state.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), LiveState.IDLE
    )
    val messages = session.messages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun start() = session.start()
    fun stop() = session.stop()

    fun sendText(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            session.addUserMessage(text)
            session.setThinking()
            try {
                val answer = dialogue.reply(text)
                session.addAssistantMessage(answer)
                session.setSpeaking()
                kotlinx.coroutines.delay(300)
            } catch (e: Exception) {
                session.addAssistantMessage("Ошибка: ${e.message ?: "не удалось получить ответ"}")
                session.setError()
                kotlinx.coroutines.delay(800)
            }
            if (session.state.value != LiveState.IDLE) {
                session.start()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(
    viewModel: LiveViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val messages by viewModel.messages.collectAsState()
    var input by remember { mutableStateOf("") }

    val isActive = state != LiveState.IDLE

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live") },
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when (state) {
                    LiveState.IDLE -> "Разговор выключен"
                    LiveState.LISTENING -> "Слушаю…"
                    LiveState.THINKING -> "Думаю…"
                    LiveState.SPEAKING -> "Говорю…"
                    LiveState.ERROR -> "Ошибка"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Без слова-активатора. Нужен ключ Groq / Gemini / GigaChat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier.size(120.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primary.copy(
                    alpha = if (isActive) 0.35f else 0.12f
                )
            ) {}

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (isActive) viewModel.stop() else viewModel.start()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    if (isActive) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isActive) "Остановить" else "Начать разговор")
            }

            Spacer(Modifier.height(16.dp))

            if (isActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Написать…") },
                        singleLine = true,
                        enabled = state == LiveState.LISTENING || state == LiveState.ERROR
                    )
                    Button(
                        onClick = {
                            viewModel.sendText(input)
                            input = ""
                        },
                        enabled = input.isNotBlank() && (state == LiveState.LISTENING || state == LiveState.ERROR)
                    ) {
                        Text("→")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    MessageBubble(msg)
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: LiveMessage) {
    val align = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
    val color = if (msg.fromUser)
        MaterialTheme.colorScheme.primaryContainer
    else
        MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
        Surface(
            color = color,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                text = msg.text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}