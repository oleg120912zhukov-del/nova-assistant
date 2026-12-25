package app.nova.ui.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.nova.core.agent.AccessibilityBridge
import app.nova.ui.onboarding.OnboardingHints
import app.nova.ui.onboarding.PermissionHint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var hints by remember { mutableStateOf(OnboardingHints.checklist(context)) }

    fun refresh() {
        hints = OnboardingHints.checklist(context)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройка") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = { refresh() }) { Text("Обновить") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Чтобы Nova работала как в референсе, включите пункты ниже.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(hints, key = { it.id }) { hint ->
                HintCard(hint) {
                    when (hint.id) {
                        "mic", "notif" -> {
                            val list = mutableListOf(Manifest.permission.RECORD_AUDIO)
                            if (Build.VERSION.SDK_INT >= 33) {
                                list += Manifest.permission.POST_NOTIFICATIONS
                            }
                            permLauncher.launch(list.toTypedArray())
                        }
                        "a11y" -> AccessibilityBridge.openAccessibilitySettings(context)
                        "battery" -> OnboardingHints.openBatterySettings(context)
                    }
                }
            }
        }
    }
}

@Composable
private fun HintCard(hint: PermissionHint, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (hint.done)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (hint.done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (hint.done) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Text(hint.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (!hint.done) {
                TextButton(onClick = onAction) { Text("Включить") }
            }
        }
    }
}
