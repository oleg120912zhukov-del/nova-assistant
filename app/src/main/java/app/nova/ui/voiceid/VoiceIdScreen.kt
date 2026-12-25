package app.nova.ui.voiceid

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nova.core.voiceid.VoiceIdEngine
import app.nova.core.voiceid.VoiceSensitivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceIdScreen(
    viewModel: VoiceIdViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val settings = uiState.settings
    val calibration = uiState.calibration

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Голос и слух") },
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
                text = "Nova может слушаться только вас. Чужие голоса и звук из видео не будут её будить.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Статус модели
            if (!uiState.modelReady) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                    )
                ) {
                    Text(
                        text = "Модель Voice ID ещё не скачана. Перейдите в «ИИ и модели» и скачайте CAM++ или ERes2NetV2.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Только мой голос
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Только мой голос", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (settings.hasProfile) "Профиль записан" else "Сначала запишите голос",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.onlyMyVoice,
                        onCheckedChange = { viewModel.setOnlyMyVoice(it) },
                        enabled = settings.hasProfile
                    )
                }
            }

            // Чувствительность
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Чувствительность", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VoiceSensitivity.entries.forEach { sens ->
                            FilterChip(
                                selected = settings.sensitivity == sens,
                                onClick = { viewModel.setSensitivity(sens) },
                                label = { Text(sens.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        text = "Если слово срабатывает слишком часто — повысьте. Если редко — понизьте.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Калибровка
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
                    Text("Запись голоса", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Нажмите и 5 раз скажите «Нова». Потом чужой голос не разбудит ассистента.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (val state = calibration) {
                        is VoiceIdEngine.CalibrationState.Idle,
                        is VoiceIdEngine.CalibrationState.Done,
                        is VoiceIdEngine.CalibrationState.Error -> {
                            Button(
                                onClick = { viewModel.startCalibration() },
                                enabled = uiState.modelReady,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (settings.hasProfile) "Записать голос заново" else "Записать голос")
                            }
                        }
                        is VoiceIdEngine.CalibrationState.Preparing -> {
                            Text("Подготовка…", style = MaterialTheme.typography.bodyMedium)
                        }
                        is VoiceIdEngine.CalibrationState.Recording -> {
                            Text(
                                text = state.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { state.current.toFloat() / state.total },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${state.current} из ${state.total}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            TextButton(onClick = { viewModel.cancelCalibration() }) {
                                Text("Отмена")
                            }
                        }
                        is VoiceIdEngine.CalibrationState.Processing -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Обработка голоса…")
                            }
                        }
                    }

                    if (calibration is VoiceIdEngine.CalibrationState.Done) {
                        Text(
                            text = "Голос записан (${calibration.profile.samplesCount} сэмплов)",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (calibration is VoiceIdEngine.CalibrationState.Error) {
                        Text(
                            text = calibration.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (settings.hasProfile) {
                        OutlinedButton(
                            onClick = { viewModel.deleteProfile() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Удалить профиль голоса")
                        }
                    }
                }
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