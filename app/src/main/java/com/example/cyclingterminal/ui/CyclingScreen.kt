package com.example.cyclingterminal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cyclingterminal.*

/** Fixed landscape dashboard; settings and long weather notices remain separate routes. */
@Composable
fun CyclingScreen(
    time: TimeInfo,
    gps: GpsData,
    heading: Float,
    rideSeconds: Long,
    wind: WindData,
    brakeAlert: Boolean,
    weatherAlert: WeatherAlert?,
    signalLevel: Int,
    networkKind: NetworkKind,
    accelData: AccelData,
    accelSpeedMps: Float,
    settings: AppSettings,
    onResetRideTimer: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAcknowledgeWeatherAlert: () -> Unit,
    weatherStatus: WeatherConnectionState = WeatherConnectionState(),
    weatherTestStatus: WeatherConnectionState = WeatherConnectionState(message = ""),
    onSaveWeatherConfiguration: (String, String, String) -> String? = { _, _, _ -> null },
    onTestWeatherConnection: (String, String, String) -> Unit = { _, _, _ -> },
    onClearWeatherConnectionTest: () -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    locationPermissionGranted: Boolean = true,
    locationServiceEnabled: Boolean = true,
    onRequestLocationPermission: () -> Unit = {},
    onOpenLocationSettings: () -> Unit = {},
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsStartAtWeather by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showSettings) { showSettings = false }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (showSettings) {
            SettingsScreen(
                settings = settings, weatherStatus = weatherStatus, weatherTestStatus = weatherTestStatus,
                startAtWeather = settingsStartAtWeather,
                onUpdateSettings = onUpdateSettings, onSaveWeatherConfiguration = onSaveWeatherConfiguration,
                onTestWeatherConnection = onTestWeatherConnection, onClearWeatherConnectionTest = onClearWeatherConnectionTest,
                onClose = { showSettings = false },
            )
        } else {
            FixedDashboard(
                time = time, gps = gps, heading = heading, rideSeconds = rideSeconds,
                wind = wind, signalLevel = signalLevel, networkKind = networkKind,
                accelData = accelData, accelSpeedMps = accelSpeedMps, settings = settings,
                weatherStatus = weatherStatus, onResetRideTimer = onResetRideTimer,
                onToggleTheme = { onUpdateSettings { it.copy(darkMode = !it.darkMode) } },
                onSettings = { settingsStartAtWeather = false; showSettings = true },
                onConfigureWeather = { settingsStartAtWeather = true; showSettings = true },
                onRefreshWeather = onRefreshWeather,
                locationPermissionGranted = locationPermissionGranted,
                locationServiceEnabled = locationServiceEnabled,
                onRequestLocationPermission = onRequestLocationPermission,
                onOpenLocationSettings = onOpenLocationSettings,
            )
        }
    }
    // The brake warning has priority. A pending weather alert is shown after it ends.
    if (weatherAlert != null && !brakeAlert) WeatherAlertDialog(weatherAlert, onAcknowledgeWeatherAlert)
    if (brakeAlert) BrakeAlertDialog()
}

@Composable
private fun WeatherAlertDialog(alert: WeatherAlert, onAcknowledge: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        modifier = Modifier.testTag("weather_alert"),
        icon = { RideIcon(RideSymbol.Alert, tint = MaterialTheme.colorScheme.error) },
        title = { Text(alert.headline.ifBlank { listOf(alert.eventType, alert.severityLabel).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "天气预警" } }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (alert.severityLabel.isNotBlank()) Text(alert.severityLabel, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                if (alert.senderName.isNotBlank()) Text("发布单位：${alert.senderName}", style = MaterialTheme.typography.bodySmall)
                Text(alert.description)
                if (alert.instruction.isNotBlank()) {
                    Text("防御指引", fontWeight = FontWeight.SemiBold)
                    Text(alert.instruction)
                }
            }
        },
        confirmButton = { Button(onClick = onAcknowledge, modifier = Modifier.testTag("acknowledge_weather_alert")) { Text("我知道了") } },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    )
}

@Composable
private fun BrakeAlertDialog() {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false,
        usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), contentAlignment = Alignment.Center) {
            val compactAlert = maxHeight < 320.dp
            Surface(Modifier.widthIn(max = 760.dp).fillMaxWidth().fillMaxHeight(.9f).testTag("brake_alert")
                .semantics { liveRegion = LiveRegionMode.Assertive }, color = Color(0xFFBA231C), contentColor = Color.White,
                shape = MaterialTheme.shapes.extraLarge) {
                Column(Modifier.fillMaxSize().padding(if (compactAlert) 16.dp else 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    RideIcon(RideSymbol.Alert, Modifier.size(if (compactAlert) 40.dp else 64.dp), Color.White)
                    InstrumentText("急刹车", Modifier.fillMaxWidth().weight(.58f), 64f,
                        color = Color.White, weight = FontWeight.Bold, align = TextAlign.Center)
                    InstrumentText("请注意前方，保持安全距离", Modifier.fillMaxWidth().weight(.42f), 26f,
                        color = Color.White, align = TextAlign.Center, maxLines = 2)
                    InstrumentText("提醒将在 3 秒后自动关闭", Modifier.fillMaxWidth().height(24.dp), 14f,
                        color = Color.White.copy(alpha = .82f), align = TextAlign.Center)
                }
            }
        }
    }
}
