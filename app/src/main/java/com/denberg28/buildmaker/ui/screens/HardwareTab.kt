package com.denberg28.buildmaker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.ui.components.SectionCard
import com.denberg28.buildmaker.ui.components.StatusPill
import com.denberg28.buildmaker.ui.state.BuildMakerUiState
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.theme.BuildMakerColors
import com.denberg28.buildmaker.ui.theme.BuildMakerSpacing
import java.util.Locale

// Hardware — Read-only bench evidence capture (Android SensorManager + ESP32 local HTTP + Serial JSON)
// No actuator or motor commands are emitted from this screen.
@Composable
fun HardwareTab(
    project: BuildProject,
    state: BuildMakerUiState,
    viewModel: BuildMakerViewModel
) {
    val sensors by viewModel.liveSensors.collectAsState()
    var sensorNotes by remember { mutableStateOf("") }
    var esp32Url by remember(project.id) { mutableStateOf(project.esp32Endpoint) }
    var rawJson by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopAndroidSensors()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = BuildMakerSpacing.ScreenHorizontalPadding,
                vertical = BuildMakerSpacing.ScreenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(BuildMakerSpacing.SectionGap)
    ) {
        SectionCard(
            title = "Android On-Device Sensors (Read-Only)",
            subtitle = "Log studio lux, enclosure vibration/tilt, or magnetic field near coils",
            headerAction = {
                StatusPill(
                    label = if (sensors.isListening) "LIVE" else "IDLE",
                    containerColor = if (sensors.isListening) BuildMakerColors.StatusPass else BuildMakerColors.BlueprintNavy
                )
            }
        ) {
            Text(
                text = if (sensors.availableSensors.isEmpty()) {
                    "No supported bench sensors detected on this device."
                } else {
                    "Detected: ${sensors.availableSensors.joinToString(", ")}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (sensors.isListening) {
                SensorReadingLine("Accel Magnitude", sensors.accelMagnitudeMs2, "m/s^2")
                SensorReadingLine("Ambient Light", sensors.lightLux, "lux")
                SensorReadingLine("Magnetic Field", sensors.magneticUt, "uT")
                SensorReadingLine("Barometer", sensors.pressureHpa, "hPa")
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = sensorNotes,
                onValueChange = { sensorNotes = it },
                label = { Text("Bench measurement note (optional)") },
                placeholder = { Text("e.g. Photo lighting check on workbench") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (sensors.isListening) viewModel.stopAndroidSensors() else viewModel.startAndroidSensors()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (sensors.isListening) "Stop Monitor" else "Start Monitor")
                }
                Button(
                    onClick = {
                        viewModel.captureAndroidSensorSnapshot(sensorNotes)
                        sensorNotes = ""
                    },
                    enabled = sensors.isListening,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Snapshot")
                }
            }
        }

        SectionCard(
            title = "ESP32 Local Telemetry Pull (Read-Only)",
            subtitle = "Connect to ESP32 SoftAP or bench Wi-Fi (GET /api/telemetry). Private LAN only; never commands actuators."
        ) {
            OutlinedTextField(
                value = esp32Url,
                onValueChange = { esp32Url = it },
                label = { Text("ESP32 Endpoint URL") },
                placeholder = { Text("http://192.168.4.1/api/telemetry") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { viewModel.fetchEsp32Telemetry(esp32Url) },
                enabled = !state.isBusyHardware && esp32Url.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isBusyHardware) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Polling ESP32...")
                } else {
                    Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Capture ESP32 Telemetry Snapshot")
                }
            }
        }

        SectionCard(
            title = "Offline Serial / Bench JSON Import",
            subtitle = "Paste a validated JSON reading from USB Serial Monitor when Wi-Fi is not used"
        ) {
            OutlinedTextField(
                value = rawJson,
                onValueChange = { rawJson = it },
                minLines = 3,
                placeholder = {
                    Text("""{"device":"ESP32-C3","fw":"0.1.0","vcc_mv":3290,"readings":[{"key":"Temp","value":25.1,"unit":"C"}]}""")
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.importSerialTelemetryJson(rawJson)
                    rawJson = ""
                },
                enabled = rawJson.isNotBlank(),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Validate & Attach JSON")
            }
        }

        SectionCard(
            title = "Recorded Bench Snapshots (${project.telemetrySnapshots.size})",
            subtitle = "Included in Markdown datasheets, PDF page 2, and ZIP Build Packs"
        ) {
            if (project.telemetrySnapshots.isEmpty()) {
                Text(
                    text = "No hardware or sensor snapshots recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                project.telemetrySnapshots.forEach { snap ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${snap.deviceLabel} • ${snap.source.displayName}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (snap.firmwareVersion.isNotBlank() || snap.notes.isNotBlank()) {
                                Text(
                                    text = listOf(snap.firmwareVersion, snap.notes)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            snap.readings.forEach { r ->
                                Text(
                                    text = "${r.key}: ${String.format(Locale.US, "%.2f", r.value)} ${r.unit}".trim(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.removeTelemetrySnapshot(snap.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete snapshot")
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SensorReadingLine(label: String, value: Double?, unit: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Text(
            text = value?.let { String.format(Locale.US, "%.2f %s", it, unit) } ?: "—",
            style = MaterialTheme.typography.labelMedium
        )
    }
}
