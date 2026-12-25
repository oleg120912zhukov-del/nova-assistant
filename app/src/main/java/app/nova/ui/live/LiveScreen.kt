package app.nova.ui.live

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.nova.core.live.LiveMessage
import app.nova.core.live.LiveSession
import app.nova.core.live.LiveState
import app.nova.core.llm.DialogueEngine
import app.nova.core.voice.AsrEngine
import app.nova.core.voice.TtsEngine
import app.nova.core.voice.VoicePipeline
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class LiveViewModel(
    private val session: LiveSession,
    dialogue: DialogueEngine,
    asr: AsrEngine,
    tts: TtsEngine
) : ViewModel() {

    private val pipeline = VoicePipeline(
        session = session,
        dialogue = dialogue,
        asr = asr,
        tts = tts,
        scope = viewModelScope
    )

    val state = session.state.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), LiveState.IDLE
    )
    val messages = session.messages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun start() = pipeline.start()
    fun stop() = pipeline.stop()
    fun sendText(text: String) = pipeline.sendText(text)

    override fun onCleared() {
        pipeline.stop()
        super.onCleared()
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
    val context = LocalContext.current

    val isActive = state != LiveState.IDLE

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.start() else {
            /* пользователь отказал — можно показать snackbar позже */
        }
    }

    fun requestStart() {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.start()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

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
                    LiveState.LISTENING -> "Слушаю… говорите"
                    LiveState.THINKING -> "Думаю…"
                    LiveState.SPEAKING -> "Говорю…"
                    LiveState.ERROR -> "Ошибка"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Голос + текст. Нужен ключ и разрешение микрофона.",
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
                    if (isActive) viewModel.stop() else requestStart()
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
                        placeholder = { Text("Или напишите…") },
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