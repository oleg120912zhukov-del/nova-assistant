package app.nova

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nova.ui.agent.AgentScreen
import app.nova.ui.agent.AgentViewModel
import app.nova.ui.assets.AssetsScreen
import app.nova.ui.assets.AssetsViewModel
import app.nova.ui.character.CharacterScreen
import app.nova.ui.character.CharacterViewModel
import app.nova.ui.keys.CloudKeysScreen
import app.nova.ui.keys.CloudKeysViewModel
import app.nova.ui.live.LiveScreen
import app.nova.ui.live.LiveViewModel
import app.nova.ui.memory.MemoryScreen
import app.nova.ui.memory.MemoryViewModel
import app.nova.ui.scenarios.ScenariosScreen
import app.nova.ui.scenarios.ScenariosViewModel
import app.nova.ui.theme.NovaTheme
import app.nova.ui.voiceid.VoiceIdScreen
import app.nova.ui.voiceid.VoiceIdViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as NovaApp

        setContent {
            NovaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var screen by remember { mutableStateOf("home") }

                    when (screen) {
                        "home" -> HomeScreen(
                            onOpenKeys = { screen = "keys" },
                            onOpenAssets = { screen = "assets" },
                            onOpenScenarios = { screen = "scenarios" },
                            onOpenVoiceId = { screen = "voiceid" },
                            onOpenAgent = { screen = "agent" },
                            onOpenLive = { screen = "live" },
                            onOpenCharacter = { screen = "character" },
                            onOpenMemory = { screen = "memory" }
                        )
                        "keys" -> {
                            val vm = remember { CloudKeysViewModel(app.keyRepository) }
                            CloudKeysScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "assets" -> {
                            val vm = remember { AssetsViewModel(app.assetManager) }
                            AssetsScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "scenarios" -> {
                            val vm = remember {
                                ScenariosViewModel(app.scenarioRepository, app.scenarioEngine)
                            }
                            ScenariosScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "voiceid" -> {
                            val vm = remember {
                                VoiceIdViewModel(app.voiceIdEngine, app.voiceIdSettingsStore)
                            }
                            VoiceIdScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "agent" -> {
                            val vm = remember { AgentViewModel(app.agentEngine) }
                            AgentScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "live" -> {
                            val vm = remember {
                                LiveViewModel(
                                    app.liveSession,
                                    app.dialogueEngine,
                                    app.asrEngine,
                                    app.ttsEngine
                                )
                            }
                            LiveScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "character" -> {
                            val vm = remember { CharacterViewModel(app.characterSettingsStore) }
                            CharacterScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                        "memory" -> {
                            val vm = remember { MemoryViewModel(app.memoryRepository) }
                            MemoryScreen(viewModel = vm, onBack = { screen = "home" })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    onOpenKeys: () -> Unit,
    onOpenAssets: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenVoiceId: () -> Unit,
    onOpenAgent: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenCharacter: () -> Unit,
    onOpenMemory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Nova",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "LLM + голос (ASR/TTS)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        HomeButton("Облачные ключи", Icons.Default.Cloud, onOpenKeys)
        HomeButton("ИИ и модели", Icons.Default.Download, onOpenAssets)
        HomeButton("Сценарии и рутины", Icons.Default.PlayArrow, onOpenScenarios)
        HomeButton("Голос и слух", Icons.Default.Mic, onOpenVoiceId)
        HomeButton("Сделай сам", Icons.Default.AutoAwesome, onOpenAgent)
        HomeButton("Live", Icons.Default.RecordVoiceOver, onOpenLive)
        HomeButton("Характер и ответы", Icons.Default.Person, onOpenCharacter)
        HomeButton("Память", Icons.Default.Memory, onOpenMemory)
    }
}

@Composable
private fun HomeButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}