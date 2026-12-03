package com.example.cyclingterminal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import com.example.cyclingterminal.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

/**
 * Fixed, bounded instrument panel. There are deliberately no scroll containers,
 * pagers, or content-dependent heights anywhere in this dashboard subtree.
 */
@Composable
internal fun FixedDashboard(
    time: TimeInfo, gps: GpsData, heading: Float, rideSeconds: Long,
    wind: WindData, signalLevel: Int, networkKind: NetworkKind,
    accelData: AccelData, accelSpeedMps: Float, settings: AppSettings,
    weatherStatus: WeatherConnectionState,
    onResetRideTimer: () -> Unit, onToggleTheme: () -> Unit, onSettings: () -> Unit,
    onConfigureWeather: () -> Unit, onRefreshWeather: () -> Unit,
    locationPermissionGranted: Boolean, locationServiceEnabled: Boolean,
    onRequestLocationPermission: () -> Unit, onOpenLocationSettings: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().testTag("dashboard")) {
        val outer = if (maxWidth < 700.dp || maxHeight < 360.dp) 8.dp else 12.dp
        val gap = if (maxWidth < 700.dp) 8.dp else 12.dp
        val landscape = maxWidth >= maxHeight
        Column(Modifier.fillMaxSize().padding(outer), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FixedToolbar(
                gps, settings, signalLevel, networkKind, locationPermissionGranted, locationServiceEnabled,
                onToggleTheme, onSettings, onRequestLocationPermission, onOpenLocationSettings,
                Modifier.fillMaxWidth().height(48.dp),
            )
            // sensorLandscape is the normal phone path. A fixed grid also handles
            // a portrait-shaped multi-window container without creating scrolling.
            if (landscape) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    FixedSpeedCard(time, gps, rideSeconds, settings, accelSpeedMps, onResetRideTimer,
                        Modifier.weight(.35f).fillMaxHeight())
                    if (settings.accelerometerMode) {
                        FixedAccelerationCard(accelData, Modifier.weight(.29f).fillMaxHeight())
                    } else {
                        FixedDirectionCard(gps, heading, Modifier.weight(.29f).fillMaxHeight())
                    }
                    FixedWeatherCard(wind, weatherStatus, settings, onConfigureWeather, onRefreshWeather,
                        Modifier.weight(.36f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                    FixedSpeedCard(time, gps, rideSeconds, settings, accelSpeedMps, onResetRideTimer,
                        Modifier.fillMaxWidth().weight(.49f))
                    Row(Modifier.fillMaxWidth().weight(.51f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        if (settings.accelerometerMode) FixedAccelerationCard(accelData, Modifier.weight(1f).fillMaxHeight())
                        else FixedDirectionCard(gps, heading, Modifier.weight(1f).fillMaxHeight())
                        FixedWeatherCard(wind, weatherStatus, settings, onConfigureWeather, onRefreshWeather,
                            Modifier.weight(1.12f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

/** Fits this individual readout to BOTH its allocated width and height. */
@Composable
internal fun InstrumentText(
    text: String,
    modifier: Modifier = Modifier,
    maxSize: Float = 16f,
    color: Color = MaterialTheme.colorScheme.onSurface,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
    tag: String? = null,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = when (align) {
        TextAlign.End -> Alignment.CenterEnd
        TextAlign.Center -> Alignment.Center
        else -> Alignment.CenterStart
    }) {
        val width = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val height = if (maxHeight == Dp.Infinity) Int.MAX_VALUE else with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)
        val typography = TextStyle(fontWeight = weight, fontFeatureSettings = "tnum")
        val size = remember(text, width, height, maxSize, maxLines, weight, density.density, density.fontScale) {
            var low = .5f
            var high = maxSize
            repeat(12) {
                val candidate = (low + high) / 2f
                val measured = measurer.measure(
                    AnnotatedString(text),
                    typography.copy(fontSize = candidate.sp, lineHeight = (candidate * 1.13f).sp),
                    softWrap = maxLines > 1, maxLines = maxLines,
                    constraints = Constraints(maxWidth = width),
                )
                if (!measured.hasVisualOverflow && measured.size.width <= width && measured.size.height <= height) low = candidate
                else high = candidate
            }
            low
        }
        Text(text, modifier = Modifier.fillMaxWidth().then(if (tag != null) Modifier.testTag(tag) else Modifier),
            style = typography.copy(fontSize = size.sp, lineHeight = (size * 1.13f).sp, textAlign = align),
            color = color, maxLines = maxLines, softWrap = maxLines > 1)
    }
}

@Composable
private fun FixedToolbar(
    gps: GpsData, settings: AppSettings, signalLevel: Int, networkKind: NetworkKind,
    permission: Boolean, locationEnabled: Boolean,
    onTheme: () -> Unit, onSettings: () -> Unit, onPermission: () -> Unit, onLocationSettings: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier) {
        val narrow = maxWidth < 650.dp
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (narrow) 4.dp else 8.dp)) {
            Box(Modifier.size(32.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                RideIcon(RideSymbol.Bike, Modifier.size(22.dp), colors.onPrimary)
            }
            InstrumentText("骑行终端", Modifier.weight(1f).fillMaxHeight(), 20f, weight = FontWeight.SemiBold)
            val statusText = when {
                settings.accelerometerMode -> "实验模式"
                !permission -> "启用定位权限"
                !locationEnabled -> "打开定位服务"
                gps.hasFix -> "GPS 已定位"
                else -> "正在搜索卫星"
            }
            val statusColor = if (settings.accelerometerMode) colors.onErrorContainer else colors.primary
            Box(Modifier.width(if (narrow) 102.dp else 124.dp).fillMaxHeight().testTag("location_status")
                .then(if (!settings.accelerometerMode && (!permission || !locationEnabled)) Modifier.clickable {
                    if (!permission) onPermission() else onLocationSettings()
                } else Modifier), contentAlignment = Alignment.Center) {
                Surface(color = if (settings.accelerometerMode) colors.errorContainer else colors.primaryContainer,
                    shape = RoundedCornerShape(50)) {
                    InstrumentText(statusText, Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 9.dp),
                        maxSize = 13f, color = statusColor, weight = FontWeight.Medium, align = TextAlign.Center)
                }
            }
            if (settings.signalEnabled && !settings.accelerometerMode) {
                FixedNetwork(signalLevel, networkKind, Modifier.width(if (narrow) 88.dp else 122.dp).height(32.dp))
            }
            IconButton(onClick = onTheme, modifier = Modifier.size(48.dp).testTag("toggle_theme")) {
                RideIcon(if (settings.darkMode) RideSymbol.Sun else RideSymbol.Moon,
                    description = if (settings.darkMode) "切换浅色模式" else "切换深色模式")
            }
            FilledTonalIconButton(onClick = onSettings, modifier = Modifier.size(48.dp).testTag("open_settings")) {
                RideIcon(RideSymbol.Settings, tint = colors.onSecondaryContainer, description = "打开设置")
            }
        }
    }
}

@Composable
private fun FixedNetwork(level: Int, kind: NetworkKind, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (kind == NetworkKind.CELLULAR) {
            Row(Modifier.height(16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(4) { index ->
                    Box(Modifier.width(3.dp).height((5 + 3 * index).dp)
                        .background(if (index < level.coerceIn(0, 4)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(1.dp)))
                }
            }
        }
        InstrumentText(when (kind) {
            NetworkKind.OFFLINE -> "无网络"
            NetworkKind.WIFI -> "Wi-Fi 已连接"
            NetworkKind.CELLULAR -> "移动 ${level.coerceIn(0, 4)}/4"
        }, Modifier.weight(1f).fillMaxHeight(), 13f, color = MaterialTheme.colorScheme.onSurfaceVariant, tag = "network_value")
    }
}

@Composable
private fun FixedSpeedCard(
    time: TimeInfo, gps: GpsData, seconds: Long, settings: AppSettings, accelSpeedMps: Float,
    onReset: () -> Unit, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.onPrimaryContainer
    val speed = if (settings.accelerometerMode) accelSpeedMps * 3.6f else if (gps.hasFix) gps.speedMps * 3.6f else Float.NaN
    Surface(modifier.testTag("hero_speed"), color = colors.primaryContainer, shape = MaterialTheme.shapes.large) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 260.dp || maxWidth < 230.dp
            val padding = if (compact) 10.dp else 14.dp
            Column(Modifier.fillMaxSize().padding(padding)) {
                Row(Modifier.fillMaxWidth().height(if (compact) 22.dp else 26.dp), verticalAlignment = Alignment.CenterVertically) {
                    InstrumentText(if (settings.accelerometerMode) "估算速度" else "实时速度", Modifier.weight(1f).fillMaxHeight(),
                        16f, color = ink, weight = FontWeight.SemiBold)
                    InstrumentText("km/h", Modifier.width(42.dp).fillMaxHeight(), 14f, color = ink, align = TextAlign.End)
                }
                InstrumentText(if (speed.isFinite()) decimal(speed) else "— —", Modifier.fillMaxWidth().weight(1f),
                    maxSize = 128f, color = ink, weight = FontWeight.SemiBold, tag = "speed_value")
                HorizontalDivider(color = ink.copy(alpha = .16f))
                Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 3.dp)) {
                        InstrumentText("骑行时长", Modifier.fillMaxWidth().weight(.38f), 13f, color = ink.copy(alpha = .8f))
                        InstrumentText(formatElapsed(seconds), Modifier.fillMaxWidth().weight(.62f), 29f,
                            color = ink, weight = FontWeight.SemiBold, tag = "ride_time_value")
                    }
                    IconButton(onClick = onReset, modifier = Modifier.size(48.dp).testTag("reset_timer")) {
                        RideIcon(RideSymbol.Refresh, Modifier.size(21.dp), ink, "骑行计时归零")
                    }
                }
                HorizontalDivider(color = ink.copy(alpha = .12f))
                Row(Modifier.fillMaxWidth().height(if (compact) 32.dp else 36.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InstrumentText("时间", Modifier.width(28.dp).fillMaxHeight(), 13f, color = ink.copy(alpha = .8f))
                    InstrumentText(time.time.ifEmpty { "— —" }, Modifier.weight(1f).fillMaxHeight(), 29f,
                        color = ink, weight = FontWeight.SemiBold, align = TextAlign.End, tag = "time_value")
                }
                InstrumentText(listOf(time.date, time.weekDay).filter { it.isNotBlank() }.joinToString(" · "),
                    Modifier.fillMaxWidth().height(if (compact) 18.dp else 22.dp), 13f,
                    color = ink.copy(alpha = .8f), tag = "date_value")
            }
        }
    }
}

@Composable
private fun FixedDirectionCard(gps: GpsData, heading: Float, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val course = gps.hasFix && gps.speedMps >= 1f && gps.bearing.isFinite()
    val safeHeading = if (heading.isFinite()) ((heading % 360) + 360) % 360 else 0f
    Surface(modifier.testTag("direction_card"), color = colors.surface, shape = MaterialTheme.shapes.large) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 260.dp || maxWidth < 210.dp
            val rowHeight = if (compact) 24.dp else 28.dp
            Column(Modifier.fillMaxSize().padding(if (compact) 10.dp else 14.dp)) {
                InstrumentText("方位与定位", Modifier.fillMaxWidth().height(24.dp), 16f,
                    color = colors.onSurface, weight = FontWeight.SemiBold)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    val diameter = min(maxWidth.value, maxHeight.value).coerceAtLeast(0f).dp
                    CompassRose(safeHeading, Modifier.size(diameter).padding(3.dp).testTag("compass"))
                }
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = .55f))
                FixedField("朝向", "${safeHeading.toInt()}° ${bearingToCardinal(safeHeading)}", rowHeight, "heading_value", primary = true)
                FixedField("行进", if (course) "${gps.bearing.toInt()}° ${bearingToCardinal(gps.bearing)}" else "—", rowHeight, "course_value")
                FixedField("卫星", if (gps.satellites > 0) "${gps.satellites} · 北斗 ${gps.beidouSatellites}" else "— · 北斗 ${gps.beidouSatellites}",
                    rowHeight, "satellites_value")
                FixedField("精度", if (gps.hasFix) "${gps.accuracy.toInt()} m" else "—", rowHeight, "accuracy_value")
            }
        }
    }
}

@Composable
private fun FixedField(label: String, value: String, height: Dp, tag: String, primary: Boolean = false) {
    Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        InstrumentText(label, Modifier.width(29.dp).fillMaxHeight(), 13f, color = MaterialTheme.colorScheme.onSurfaceVariant)
        InstrumentText(value, Modifier.weight(1f).fillMaxHeight(), 17f,
            color = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            weight = FontWeight.Medium, align = TextAlign.End, tag = tag)
    }
}

@Composable
private fun FixedAccelerationCard(data: AccelData, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier.testTag("acceleration_card"), color = colors.surface, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            InstrumentText("加速度传感器", Modifier.fillMaxWidth().height(26.dp), 16f, weight = FontWeight.SemiBold)
            InstrumentText("实验模式 · 速度可能漂移", Modifier.fillMaxWidth().height(34.dp), 12f, color = colors.error,
                maxLines = 2, tag = "experiment_status")
            listOf("X 轴" to data.x, "Y 轴" to data.y, "Z 轴" to data.z, "|a|" to data.magnitude).forEachIndexed { index, (label, value) ->
                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InstrumentText(label, Modifier.width(32.dp).fillMaxHeight(), 14f, color = colors.onSurfaceVariant)
                    InstrumentText(decimal(value, 2), Modifier.weight(1f).fillMaxHeight(), 25f, weight = FontWeight.Medium,
                        align = TextAlign.End, tag = "accel_value_$index")
                }
            }
            InstrumentText("单位 m/s²", Modifier.fillMaxWidth().height(18.dp), 12f, color = colors.onSurfaceVariant)
            InstrumentText("定位与信号监听已暂停", Modifier.fillMaxWidth().height(26.dp), 12f,
                color = colors.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
private fun FixedWeatherCard(
    wind: WindData, status: WeatherConnectionState, settings: AppSettings,
    onConfigure: () -> Unit, onRefresh: () -> Unit, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val hasWeather = settings.windEnabled && (wind.tempC.isFinite() || wind.condition.isNotBlank() || wind.speedKmh.isFinite())
    val windy = settings.windEnabled && wind.speedKmh.isFinite() && wind.speedKmh >= settings.windThreshold
    val rainy = settings.windEnabled && wind.precipType == "rain"
    Surface(modifier.testTag("weather_card"), color = colors.surface, shape = MaterialTheme.shapes.large) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 260.dp || maxWidth < 240.dp
            Column(Modifier.fillMaxSize().padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 10.dp)) {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    RideIcon(RideSymbol.Weather, Modifier.size(20.dp), colors.primary)
                    Spacer(Modifier.width(6.dp))
                    InstrumentText(if (settings.windEnabled) wind.cityName.ifBlank { "沿途天气" } else "天气已关闭",
                        Modifier.weight(1f).fillMaxHeight(), 18f, weight = FontWeight.SemiBold, maxLines = 2, tag = "city_value")
                    IconButton(onClick = onRefresh, enabled = settings.windEnabled && status.status != WeatherStatus.UNCONFIGURED && status.status != WeatherStatus.UPDATING,
                        modifier = Modifier.size(48.dp).testTag("refresh_weather")) {
                        RideIcon(RideSymbol.Refresh, Modifier.size(21.dp), description = "刷新天气")
                    }
                }
                if (hasWeather) {
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InstrumentText(if (wind.tempC.isFinite()) "${wind.tempC.toInt()}°C" else "—", Modifier.weight(.58f).fillMaxHeight(),
                            48f, weight = FontWeight.SemiBold, tag = "temperature_value")
                        InstrumentText(wind.condition.ifBlank { "天气实况" }, Modifier.weight(.42f).fillMaxHeight(),
                            18f, color = colors.onSurfaceVariant, maxLines = 2, tag = "condition_value")
                    }
                    InstrumentText(listOf(wind.directionText.ifBlank { "风向 —" }, wind.windLevel).filter { it.isNotBlank() }.joinToString(" · "),
                        Modifier.fillMaxWidth().height(if (compact) 22.dp else 26.dp), 16f,
                        color = colors.onSurfaceVariant, tag = "wind_direction_value")
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = .55f))
                    Row(Modifier.fillMaxWidth().height(if (compact) 44.dp else 52.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeatherMetric("风速 km/h", if (wind.speedKmh.isFinite()) decimal(wind.speedKmh) else "—",
                            Modifier.weight(1f).fillMaxHeight(), "wind_speed_value")
                        WeatherMetric("湿度", wind.humidity.ifBlank { "—" }, Modifier.weight(.8f).fillMaxHeight(), "humidity_value")
                    }
                    Row(Modifier.fillMaxWidth().height(26.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (windy) FixedWarning("大风", Color(0xFF604500), Color(0xFFFFE59A), Modifier.weight(1f).fillMaxHeight(), "wind_warning")
                        if (rainy) FixedWarning(if (wind.precipAmount.isFinite()) "雨 ${decimal(wind.precipAmount)} mm" else "正在降雨",
                            Color(0xFF064A70), Color(0xFFCBEAFC), Modifier.weight(if (windy) 1.5f else 1f).fillMaxHeight(), "rain_warning")
                        if (!windy && !rainy) InstrumentText("天气数据：和风天气", Modifier.fillMaxSize(), 12f, color = colors.onSurfaceVariant)
                    }
                    val footer = when {
                        status.status == WeatherStatus.ERROR -> "更新失败 · 设置中查看详情"
                        status.alertMessage.isNotBlank() -> "预警暂不可用 · 设置中查看详情"
                        status.status == WeatherStatus.UPDATING -> "正在更新 · 保留上次实况"
                        status.updatedAtMillis > 0L -> "${weatherUpdateTime(status.updatedAtMillis)} 更新 · 和风天气"
                        else -> "和风天气 · 每分钟自动更新"
                    }
                    InstrumentText(footer, Modifier.fillMaxWidth().height(26.dp)
                        .semantics { contentDescription = listOf(footer, status.message, status.alertMessage).filter { it.isNotBlank() }.joinToString("。") },
                        12f, color = if (status.status == WeatherStatus.ERROR || status.alertMessage.isNotBlank()) colors.error else colors.onSurfaceVariant,
                        maxLines = 2, tag = "weather_status")
                } else {
                    val message = when {
                        !settings.windEnabled -> "天气与风速显示已关闭"
                        status.status == WeatherStatus.UNCONFIGURED -> "填写天气 API\n即可显示当地实况"
                        status.status == WeatherStatus.WAITING_FOR_LOCATION -> "等待定位\n也可以在设置中指定城市"
                        status.status == WeatherStatus.UPDATING -> "正在获取当地天气…"
                        status.status == WeatherStatus.ERROR -> "天气获取失败\n请在设置中查看具体原因"
                        else -> status.message.ifBlank { "暂时没有天气数据" }
                    }
                    InstrumentText(message, Modifier.fillMaxWidth().weight(1f), 18f, color = colors.onSurfaceVariant,
                        maxLines = 4, tag = "weather_status")
                    Button(onClick = onConfigure, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("configure_weather")) {
                        InstrumentText(if (status.status == WeatherStatus.UNCONFIGURED) "配置天气 API" else "天气设置",
                            Modifier.fillMaxSize(), 15f, color = colors.onPrimary, weight = FontWeight.SemiBold, align = TextAlign.Center)
                    }
                    InstrumentText("数据来源：和风天气", Modifier.fillMaxWidth().height(26.dp), 12f, color = colors.onSurfaceVariant)
                }
            }
            if (status.status == WeatherStatus.UPDATING && settings.windEnabled) {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun WeatherMetric(label: String, value: String, modifier: Modifier, tag: String) {
    Column(modifier.padding(vertical = 2.dp)) {
        InstrumentText(label, Modifier.fillMaxWidth().weight(.36f), 12f, color = MaterialTheme.colorScheme.onSurfaceVariant)
        InstrumentText(value, Modifier.fillMaxWidth().weight(.64f), 25f, weight = FontWeight.SemiBold, tag = tag)
    }
}

@Composable
private fun FixedWarning(text: String, ink: Color, background: Color, modifier: Modifier, tag: String) {
    Surface(modifier.testTag(tag), color = background, shape = RoundedCornerShape(50)) {
        InstrumentText(text, Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 3.dp), 13f,
            color = ink, weight = FontWeight.SemiBold, align = TextAlign.Center)
    }
}

private fun weatherUpdateTime(millis: Long): String = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(millis))
