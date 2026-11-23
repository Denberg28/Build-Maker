package com.denberg28.buildmaker.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import com.denberg28.buildmaker.model.TelemetryReading
import com.denberg28.buildmaker.model.TelemetrySnapshot
import com.denberg28.buildmaker.model.TelemetrySource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

// Hardware — Android on-device sensor snapshot monitor (read-only)
// Captures ambient lux, 3-axis acceleration, magnetic field magnitude, and barometric pressure
// when present on the device. Always call stop() when leaving the Hardware tab or backgrounding.
data class LiveAndroidSensors(
    val isListening: Boolean = false,
    val accelMagnitudeMs2: Double? = null,
    val accelX: Double? = null,
    val accelY: Double? = null,
    val accelZ: Double? = null,
    val lightLux: Double? = null,
    val magneticUt: Double? = null,
    val pressureHpa: Double? = null,
    val availableSensors: List<String> = emptyList()
)

class DeviceSensorMonitor(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val _state = MutableStateFlow(LiveAndroidSensors(availableSensors = detectSensors()))
    val state: StateFlow<LiveAndroidSensors> = _state.asStateFlow()

    private fun detectSensors(): List<String> {
        val mgr = sensorManager ?: return emptyList()
        val found = mutableListOf<String>()
        if (mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null) found += "Accelerometer"
        if (mgr.getDefaultSensor(Sensor.TYPE_LIGHT) != null) found += "Ambient Light"
        if (mgr.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null) found += "Magnetometer"
        if (mgr.getDefaultSensor(Sensor.TYPE_PRESSURE) != null) found += "Barometer"
        return found
    }

    fun start() {
        val mgr = sensorManager ?: return
        if (_state.value.isListening) return

        listOf(
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_PRESSURE
        ).forEach { type ->
            mgr.getDefaultSensor(type)?.let { sensor ->
                mgr.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        _state.value = _state.value.copy(isListening = true)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        if (_state.value.isListening) {
            _state.value = _state.value.copy(isListening = false)
        }
    }

    fun buildSnapshot(notes: String = ""): TelemetrySnapshot? {
        val s = _state.value
        val readings = mutableListOf<TelemetryReading>()
        s.accelMagnitudeMs2?.let { readings += TelemetryReading("Accel Magnitude", it, "m/s^2") }
        s.accelX?.let { readings += TelemetryReading("Accel X", it, "m/s^2") }
        s.accelY?.let { readings += TelemetryReading("Accel Y", it, "m/s^2") }
        s.accelZ?.let { readings += TelemetryReading("Accel Z", it, "m/s^2") }
        s.lightLux?.let { readings += TelemetryReading("Ambient Light", it, "lux") }
        s.magneticUt?.let { readings += TelemetryReading("Magnetic Field", it, "uT") }
        s.pressureHpa?.let { readings += TelemetryReading("Barometric Pressure", it, "hPa") }

        if (readings.isEmpty()) return null

        val label = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
        return TelemetrySnapshot(
            source = TelemetrySource.ANDROID_SENSOR,
            deviceLabel = label,
            firmwareVersion = "Android ${Build.VERSION.RELEASE}",
            readings = readings,
            notes = notes.ifBlank { "On-device bench capture" }
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0].toDouble()
                val y = event.values[1].toDouble()
                val z = event.values[2].toDouble()
                val mag = sqrt(x * x + y * y + z * z)
                _state.value = _state.value.copy(
                    accelMagnitudeMs2 = mag,
                    accelX = x,
                    accelY = y,
                    accelZ = z
                )
            }
            Sensor.TYPE_LIGHT -> {
                _state.value = _state.value.copy(lightLux = event.values[0].toDouble())
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val x = event.values[0].toDouble()
                val y = event.values[1].toDouble()
                val z = event.values[2].toDouble()
                _state.value = _state.value.copy(magneticUt = sqrt(x * x + y * y + z * z))
            }
            Sensor.TYPE_PRESSURE -> {
                _state.value = _state.value.copy(pressureHpa = event.values[0].toDouble())
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
