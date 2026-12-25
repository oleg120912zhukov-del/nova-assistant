package app.nova

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nova.ui.agent.AgentScreen
import app.nova.ui.agent.AgentViewModel
import app.nova.ui.assets.AssetsScreen
import app.nova.ui.assets.AssetsViewModel
import app.nova.ui.keys.CloudKeysScreen
import app.nova.ui.keys.CloudKeysViewModel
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
                            onOpenAgent = { screen = "agent" }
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
    onOpenAgent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Nova",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Этапы 1–4",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
        )

        Button(onClick = onOpenKeys, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Icon(Icons.Default.Cloud, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Облачные ключи")
        }

        Button(onClick = onOpenAssets, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Icon(Icons.Default.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("ИИ и модели (ассеты)")
        }

        Button(onClick = onOpenScenarios, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Сценарии и рутины")
        }

        Button(onClick = onOpenVoiceId, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Голос и слух (Voice ID)")
        }

        Button(onClick = onOpenAgent, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Сделай сам (Agent)")
        }
    }
}