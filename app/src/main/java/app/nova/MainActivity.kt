package app.nova

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.nova.service.NovaForegroundService
import app.nova.ui.agent.AgentScreen
import app.nova.ui.agent.AgentViewModel
import app.nova.ui.assets.AssetsScreen
import app.nova.ui.assets.AssetsViewModel
import app.nova.ui.character.CharacterScreen
import app.nova.ui.character.CharacterViewModel
import app.nova.ui.components.NovaOrb
import app.nova.ui.keys.CloudKeysScreen
import app.nova.ui.keys.CloudKeysViewModel
import app.nova.ui.live.LiveScreen
import app.nova.ui.live.LiveViewModel
import app.nova.ui.memory.MemoryScreen
import app.nova.ui.memory.MemoryViewModel
import app.nova.ui.scenarios.ScenariosScreen
import app.nova.ui.scenarios.ScenariosViewModel
import app.nova.ui.setup.SetupScreen
import app.nova.ui.theme.NovaTheme
import app.nova.ui.voiceid.VoiceIdScreen
import app.nova.ui.voiceid.VoiceIdViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as NovaApp
        val fromWake = intent?.getBooleanExtra(NovaForegroundService.EXTRA_FROM_WAKE, false) == true

        setContent {
            NovaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var screen by remember {
                        mutableStateOf(if (fromWake) "live" else "home")
                    }

                    when (screen) {
                        "home" -> HomeScreen(
                            onOpenKeys = { screen = "keys" },
                            onOpenAssets = { screen = "assets" },
                            onOpenScenarios = { screen = "scenarios" },
                            onOpenVoiceId = { screen = "voiceid" },
                            onOpenAgent = { screen = "agent" },
                            onOpenLive = { screen = "live" },
                            onOpenCharacter = { screen = "character" },
                            onOpenMemory = { screen = "memory" },
                            onOpenSetup = { screen = "setup" }
                        )
                        "setup" -> SetupScreen(onBack = { screen = "home" })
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
                                    app.ttsEngine,
                                    app.agentEngine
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
    onOpenMemory: () -> Unit,
    onOpenSetup: () -> Unit
) {
    val context = LocalContext.current
    var wakeEnabled by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            NovaForegroundService.start(context)
            wakeEnabled = true
        }
    }

    fun toggleWake() {
        if (wakeEnabled) {
            NovaForegroundService.stop(context)
            wakeEnabled = false
            return
        }
        val need = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) need += Manifest.permission.POST_NOTIFICATIONS
        val missing = need.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            NovaForegroundService.start(context)
            wakeEnabled = true
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NovaOrb(size = 96.dp, active = wakeEnabled)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Nova",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "v0.4 · ключи Grok/GigaChat · Live",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Hearing, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Слушать «Нова»", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (wakeEnabled) "Сервис активен" else "Фоновое прослушивание",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = wakeEnabled, onCheckedChange = { toggleWake() })
            }
        }

        HomeButton("Настройка (права)", Icons.Default.Settings, onOpenSetup)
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
