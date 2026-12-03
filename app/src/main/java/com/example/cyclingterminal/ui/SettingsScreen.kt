@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.cyclingterminal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.cyclingterminal.AppSettings
import com.example.cyclingterminal.WeatherConnectionState
import com.example.cyclingterminal.WeatherStatus
import java.util.Locale

@Composable
internal fun SettingsScreen(
    settings: AppSettings,
    weatherStatus: WeatherConnectionState,
    weatherTestStatus: WeatherConnectionState,
    startAtWeather: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSaveWeatherConfiguration: (String, String, String) -> String?,
    onTestWeatherConnection: (String, String, String) -> Unit,
    onClearWeatherConnectionTest: () -> Unit,
    onClose: () -> Unit,
) {
    var host by rememberSaveable(settings.weatherApiHost) { mutableStateOf(settings.weatherApiHost) }
    // Credential drafts are intentionally not copied into Android's saved-instance-state bundle.
    // MainActivity handles rotation in place; saved credentials are restored from encrypted storage.
    var key by remember(settings.weatherApiKey) { mutableStateOf(settings.weatherApiKey) }
    var city by rememberSaveable(settings.cityName) { mutableStateOf(settings.cityName) }
    var showKey by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf("") }
    var saveFailed by remember { mutableStateOf(false) }
    var discardDialog by remember { mutableStateOf(false) }
    val dirty = host.trim() != settings.weatherApiHost || key.trim() != settings.weatherApiKey || city.trim() != settings.cityName
    val focus = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current
    val scroll = rememberScrollState()
    val close = { if (dirty) discardDialog = true else onClose() }
    BackHandler { close() }
    LaunchedEffect(startAtWeather) { if (startAtWeather) scroll.scrollTo(0) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().testTag("settings"), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = close, modifier = Modifier.testTag("close_settings")) {
                RideIcon(RideSymbol.Back, description = "返回仪表盘")
            }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text("设置", style = MaterialTheme.typography.titleLarge)
                Text("按你的骑行习惯调整", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f).widthIn(max = 760.dp).fillMaxWidth().verticalScroll(scroll)
            .padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SettingsSection(RideSymbol.Weather, "天气服务", "和风天气 · 自定义 API") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(if (settings.weatherApiHost.isBlank() || settings.weatherApiKey.isBlank()) "尚未配置" else "已保存配置")
                }
                Text("填写你在和风天气控制台获得的专属 API Host 和 API Key。其他天气服务的接口暂不适用。",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it; saveMessage = ""; onClearWeatherConnectionTest() },
                    modifier = Modifier.fillMaxWidth().testTag("weather_host"),
                    label = { Text("API Host") },
                    placeholder = { Text("例如：abc123.qweatherapi.com") },
                    supportingText = { Text("填写专属域名，也可粘贴 https://域名；无需接口路径。") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it; saveMessage = ""; onClearWeatherConnectionTest() },
                    modifier = Modifier.fillMaxWidth().testTag("weather_key"),
                    label = { Text("API Key") },
                    placeholder = { Text("粘贴你的 API Key") },
                    supportingText = { Text("密钥加密保存在本机，可随时修改或清除。") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            RideIcon(if (showKey) RideSymbol.EyeOff else RideSymbol.Eye, description = if (showKey) "隐藏 API Key" else "显示 API Key")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; saveMessage = ""; onClearWeatherConnectionTest() },
                    modifier = Modifier.fillMaxWidth().testTag("weather_city"),
                    label = { Text("天气城市（可选）") }, placeholder = { Text("留空，自动使用当前位置") },
                    supportingText = { Text("可填写城市名，如北京。未填写时根据定位更新天气。") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { city = ""; saveMessage = ""; onClearWeatherConnectionTest() }, modifier = Modifier.testTag("automatic_city")) { Text("使用自动定位") }
                    TextButton(onClick = { host = ""; key = ""; saveMessage = ""; onClearWeatherConnectionTest() }) { Text("清空凭据") }
                }
                if (dirty) Text("天气配置尚未保存", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        focus.clearFocus()
                        val error = onSaveWeatherConfiguration(host, key, city)
                        saveFailed = error != null
                        saveMessage = error ?: when {
                            host.isBlank() && key.isBlank() -> "天气凭据已清除"
                            !settings.windEnabled -> "已保存。打开“天气与风速”后开始更新。"
                            else -> "已保存，正在刷新天气"
                        }
                        if (error == null) showKey = false
                    }, modifier = Modifier.testTag("save_weather")) {
                        RideIcon(RideSymbol.Check, Modifier.size(18.dp), MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(6.dp)); Text("保存并刷新")
                    }
                    OutlinedButton(onClick = {
                        focus.clearFocus(); saveMessage = ""; onTestWeatherConnection(host, key, city)
                    }, enabled = weatherTestStatus.status != WeatherStatus.UPDATING,
                        modifier = Modifier.testTag("test_weather")) { Text(if (weatherTestStatus.status == WeatherStatus.UPDATING) "正在测试…" else "测试连接") }
                }
                if (saveMessage.isNotBlank()) Text(saveMessage, modifier = Modifier.testTag("weather_save_result"),
                    color = if (saveFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium)
                if (weatherTestStatus.message.isNotBlank()) {
                    ConnectionMessage(weatherTestStatus, "连接测试")
                }
                if (settings.weatherApiHost.isNotBlank() && weatherStatus.message.isNotBlank()) {
                    ConnectionMessage(weatherStatus, "当前状态")
                }
                TextButton(onClick = { uriHandler.openUri("https://dev.qweather.com/docs/configuration/api-config/") }) {
                    Text("在哪里获取 API Host 和 Key？")
                }
            }

            SettingsSection(RideSymbol.Sun, "显示", "以下设置更改后立即生效") {
                SettingToggle("深色模式", "夜间使用更柔和的深色界面", settings.darkMode, "dark_mode") { value -> onUpdateSettings { it.copy(darkMode = value) } }
                SectionDivider()
                SettingToggle("天气与风速", "显示当地天气、风向、风力与降雨提醒", settings.windEnabled, "wind_enabled") { value -> onUpdateSettings { it.copy(windEnabled = value) } }
                SectionDivider()
                SettingToggle("网络状态", "显示 Wi-Fi、移动网络及信号强度", settings.signalEnabled, "signal_enabled") { value -> onUpdateSettings { it.copy(signalEnabled = value) } }
            }
            SettingsSection(RideSymbol.Alert, "骑行提醒", "调整提醒的灵敏度") {
                SettingToggle("急刹车提醒", "触发时显示红色提醒并震动，3 秒后关闭", settings.brakeAlertEnabled, "brake_enabled") { value -> onUpdateSettings { it.copy(brakeAlertEnabled = value) } }
                SettingRange("急刹车阈值", "${decimal(settings.brakeThreshold)} m/s²", settings.brakeThreshold, 2f..8f, "brake_threshold") { value -> onUpdateSettings { it.copy(brakeThreshold = value) } }
                SectionDivider()
                SettingRange("大风提醒阈值", "${settings.windThreshold.toInt()} km/h", settings.windThreshold, 5f..50f, "wind_threshold") { value -> onUpdateSettings { it.copy(windThreshold = value) } }
            }
            SettingsSection(RideSymbol.Compass, "罗盘校准", "修正手机安装角度带来的方向偏差") {
                SettingRange("手动校准角度", String.format(Locale.US, "%+.0f°", settings.compassOffset), settings.compassOffset, -180f..180f, "compass_offset") { value -> onUpdateSettings { it.copy(compassOffset = value) } }
                TextButton(onClick = { onUpdateSettings { it.copy(compassOffset = 0f) } }) { Text("恢复为 0°") }
            }
            SettingsSection(RideSymbol.Signal, "实验性功能", "纯加速度计测速") {
                Text("速度由加速度积分估算，可能出现明显漂移。开启后暂停卫星定位与信号监听；不会关闭手机的移动数据。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                SettingToggle("纯加速度计测量", "显示估算速度和 X / Y / Z 原始数据", settings.accelerometerMode, "accelerometer_mode") { value -> onUpdateSettings { it.copy(accelerometerMode = value) } }
            }
            Text("骑行终端 2.1\n基于 CyclingTerminal 开源项目", Modifier.padding(horizontal = 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (discardDialog) {
        AlertDialog(onDismissRequest = { discardDialog = false }, title = { Text("天气配置尚未保存") },
            text = { Text("返回后将放弃本次输入。其他已调整的设置会保留。") },
            confirmButton = { TextButton(onClick = { discardDialog = false; onClose() }) { Text("放弃并返回") } },
            dismissButton = { TextButton(onClick = { discardDialog = false }) { Text("继续编辑") } })
    }
}

@Composable
private fun ConnectionMessage(state: WeatherConnectionState, label: String) {
    val error = state.status == WeatherStatus.ERROR
    Surface(color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(state.message, style = MaterialTheme.typography.bodySmall)
            if (state.alertMessage.isNotBlank()) Text(state.alertMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            if (state.status == WeatherStatus.UPDATING) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsSection(symbol: RideSymbol, title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardHeading(symbol, title)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun SectionDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))

@Composable
private fun SettingToggle(title: String, subtitle: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag).semantics { contentDescription = title })
    }
}

@Composable
private fun SettingRange(title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(valueText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value.coerceIn(range), onValueChange = onChange, valueRange = range,
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = title; stateDescription = valueText })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${range.start.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${range.endInclusive.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
