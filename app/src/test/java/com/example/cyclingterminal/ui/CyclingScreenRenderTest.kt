package com.example.cyclingterminal.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.core.app.ApplicationProvider
import com.example.cyclingterminal.AccelData
import com.example.cyclingterminal.AppSettings
import com.example.cyclingterminal.GpsData
import com.example.cyclingterminal.NetworkKind
import com.example.cyclingterminal.TimeInfo
import com.example.cyclingterminal.WeatherConnectionState
import com.example.cyclingterminal.WeatherStatus
import com.example.cyclingterminal.WindData
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/**
 * Fixed landscape instrument acceptance tests. Native Skia draws the real
 * Android/Compose View tree; fixture data and credentials are synthetic.
 * No dashboard scroll semantics or off-window controls are permitted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "zh-rCN-w800dp-h360dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class CyclingScreenRenderTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun screen(
        dark: Boolean = false,
        fontScale: Float = 1f,
        accelerometerMode: Boolean = false,
        configured: Boolean = true,
        severeWeather: Boolean = false,
        locationGranted: Boolean = true,
    ) {
        compose.activityRule.scenario.onActivity { activity ->
            WindowCompat.setDecorFitsSystemWindows(activity.window, false)
            WindowInsetsControllerCompat(activity.window, activity.window.decorView)
                .hide(WindowInsetsCompat.Type.systemBars())
        }
        compose.setContent {
            var settings by remember { mutableStateOf(AppSettings(
                darkMode = dark,
                accelerometerMode = accelerometerMode,
                cityName = "沭阳",
                weatherApiHost = if (configured) "sample.re.qweatherapi.com" else "",
                weatherApiKey = if (configured) "example-key-for-ui-test" else "",
            )) }
            val density = LocalDensity.current
            val weather = when {
                !configured -> WindData()
                severeWeather -> WindData(speedKmh = 47.9f, directionDeg = 90f,
                    directionText = "东北风", windLevel = "6级", tempC = -12f,
                    humidity = "100%", cityName = "内蒙古自治区呼和浩特市", condition = "雷阵雨伴有冰雹",
                    precipType = "rain", precipAmount = 12.5f)
                else -> WindData(speedKmh = 12f, directionDeg = 90f,
                    directionText = "东北风", windLevel = "2级", tempC = 18f,
                    humidity = "62%", cityName = "沭阳", condition = "多云",
                    precipType = "none", precipAmount = 0f)
            }
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CyclingTerminalTheme(darkTheme = settings.darkMode) {
                    CyclingScreen(
                        time = TimeInfo("08:42:16", "2026年12月3日", "星期四"),
                        gps = GpsData(hasFix = locationGranted, speedMps = 7.33f, bearing = 36f,
                            latitude = 34.12, longitude = 118.79, accuracy = 4.2f,
                            satellites = 24, beidouSatellites = 10, altitude = 18.0),
                        heading = 36f,
                        rideSeconds = 5025L,
                        wind = weather,
                        brakeAlert = false,
                        weatherAlert = null,
                        signalLevel = 3,
                        networkKind = NetworkKind.CELLULAR,
                        accelData = AccelData(0.1f, -0.2f, 0.3f, 0.37f),
                        accelSpeedMps = 7.33f,
                        settings = settings,
                        weatherStatus = if (configured)
                            WeatherConnectionState(WeatherStatus.READY, "天气已更新", 1796258536000L)
                        else WeatherConnectionState(),
                        weatherTestStatus = WeatherConnectionState(message = ""),
                        locationPermissionGranted = locationGranted,
                        onResetRideTimer = {},
                        onUpdateSettings = { settings = it(settings) },
                        onAcknowledgeWeatherAlert = {},
                        onSaveWeatherConfiguration = { _, _, _ -> null },
                        onTestWeatherConnection = { _, _, _ -> },
                        onRefreshWeather = {},
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun assertNoScroll(node: SemanticsNode) {
        assertFalse("Dashboard node ${node.id} exposes ScrollBy", node.config.contains(SemanticsActions.ScrollBy))
        assertFalse("Dashboard node ${node.id} exposes a vertical scroll range", node.config.contains(SemanticsProperties.VerticalScrollAxisRange))
        assertFalse("Dashboard node ${node.id} exposes a horizontal scroll range", node.config.contains(SemanticsProperties.HorizontalScrollAxisRange))
        node.children.forEach(::assertNoScroll)
    }

    private fun completeBounds(tag: String, viewport: DpRect): DpRect {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true)
        node.assertIsDisplayed()
        // Unclipped bounds expose overflow that assertIsDisplayed would accept.
        val bounds = node.getUnclippedBoundsInRoot()
        val epsilon = .5f
        assertTrue("$tag has no width/height: $bounds", bounds.right.value > bounds.left.value && bounds.bottom.value > bounds.top.value)
        assertTrue("$tag extends left of viewport: $bounds / $viewport", bounds.left.value >= viewport.left.value - epsilon)
        assertTrue("$tag extends above viewport: $bounds / $viewport", bounds.top.value >= viewport.top.value - epsilon)
        assertTrue("$tag extends right of viewport: $bounds / $viewport", bounds.right.value <= viewport.right.value + epsilon)
        assertTrue("$tag extends below viewport: $bounds / $viewport", bounds.bottom.value <= viewport.bottom.value + epsilon)
        return bounds
    }

    private fun assertFixedDashboard(accelerometerMode: Boolean = false, configured: Boolean = true, severeWeather: Boolean = false) {
        val dashboard = compose.onNodeWithTag("dashboard", useUnmergedTree = true)
        dashboard.assertIsDisplayed()
        val root = dashboard.fetchSemanticsNode()
        assertNoScroll(root)
        val viewport = dashboard.getUnclippedBoundsInRoot()
        val tags = mutableListOf("hero_speed", "speed_value", "reset_timer", "time_value", "ride_time_value", "date_value",
            "weather_card", "city_value", "weather_status", "open_settings", "toggle_theme")
        if (configured) tags += listOf("temperature_value", "condition_value", "wind_direction_value", "wind_speed_value", "humidity_value")
        else tags += "configure_weather"
        if (severeWeather) tags += listOf("wind_warning", "rain_warning")
        if (accelerometerMode) tags += listOf("acceleration_card", "accel_value_0", "accel_value_1", "accel_value_2", "accel_value_3")
        else tags += listOf("direction_card", "compass", "heading_value", "course_value", "satellites_value", "accuracy_value")
        val before = tags.associateWith { completeBounds(it, viewport) }
        for (tag in listOf("open_settings", "reset_timer", "toggle_theme")) {
            compose.onNodeWithTag(tag, useUnmergedTree = true)
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        dashboard.performTouchInput { swipeUp(); swipeDown(); swipeLeft(); swipeRight() }
        compose.waitForIdle()
        for (tag in tags) {
            assertEquals("Swiping moved $tag", before.getValue(tag), completeBounds(tag, viewport))
        }
        assertNoScroll(dashboard.fetchSemanticsNode())
    }

    private fun capture(name: String, tag: String = "dashboard") {
        val node = compose.onNodeWithTag(tag)
        node.assertIsDisplayed()
        // PixelCopy waits for physical frame-commit callbacks unavailable in a
        // headless JVM. Native Skia draws the actual View tree instead.
        val bounds = node.fetchSemanticsNode().boundsInWindow
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            check(view.width > 0 && view.height > 0)
            val full = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(full))
            val left = bounds.left.toInt().coerceIn(0, full.width - 1)
            val top = bounds.top.toInt().coerceIn(0, full.height - 1)
            val width = bounds.width.toInt().coerceIn(1, full.width - left)
            val height = bounds.height.toInt().coerceIn(1, full.height - top)
            Bitmap.createBitmap(full, left, top, width, height)
        }
        val output = File("build/reports/screenshots/$name.png")
        checkNotNull(output.parentFile).mkdirs()
        output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    private fun verify(name: String, fontScale: Float = 1f) {
        screen(fontScale = fontScale)
        assertFixedDashboard()
        capture(name)
    }

    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun shortLandscape592() = verify("fixed_592x320")
    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun shortLandscape592LargeText() = verify("fixed_592x320_font150", 1.5f)
    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun shortLandscape592LargestText() = verify("fixed_592x320_font200", 2f)

    @Test @Config(qualifiers = "zh-rCN-w640dp-h360dp-land-mdpi")
    fun compactLandscape640() = verify("fixed_640x360")
    @Test @Config(qualifiers = "zh-rCN-w640dp-h360dp-land-mdpi")
    fun compactLandscape640LargeText() = verify("fixed_640x360_font150", 1.5f)
    @Test @Config(qualifiers = "zh-rCN-w640dp-h360dp-land-mdpi")
    fun compactLandscape640LargestText() = verify("fixed_640x360_font200", 2f)

    @Test fun standardLandscape800() = verify("fixed_800x360")
    @Test fun standardLandscape800LargeText() = verify("fixed_800x360_font150", 1.5f)
    @Test fun standardLandscape800LargestText() = verify("fixed_800x360_font200", 2f)

    @Test @Config(qualifiers = "zh-rCN-w915dp-h412dp-land-mdpi")
    fun largeLandscape915() = verify("fixed_915x412")
    @Test @Config(qualifiers = "zh-rCN-w915dp-h412dp-land-mdpi")
    fun largeLandscape915LargeText() = verify("fixed_915x412_font150", 1.5f)
    @Test @Config(qualifiers = "zh-rCN-w915dp-h412dp-land-mdpi")
    fun largeLandscape915LargestText() = verify("fixed_915x412_font200", 2f)

    @Test fun reverseLandscape() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val display = context.getSystemService(WindowManager::class.java).defaultDisplay
        Shadows.shadowOf(display).setRotation(Surface.ROTATION_270)
        verify("fixed_reverse_800x360")
    }

    @Test @Config(qualifiers = "zh-rCN-w640dp-h360dp-land-mdpi")
    fun nightMode() {
        screen(dark = true, fontScale = 1.5f)
        assertFixedDashboard()
        capture("fixed_night_640x360")
    }

    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun unconfiguredWeatherFitsWithoutScrolling() {
        screen(configured = false, fontScale = 2f)
        assertFixedDashboard(configured = false)
        capture("fixed_unconfigured_592x320_font200")
    }

    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun windAndRainAndLongWeatherFitTogether() {
        screen(severeWeather = true, fontScale = 2f)
        assertFixedDashboard(severeWeather = true)
        capture("fixed_wind_rain_592x320_font200")
    }

    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun missingLocationPermissionFits() {
        screen(locationGranted = false, fontScale = 2f)
        assertFixedDashboard()
        capture("fixed_no_location_592x320_font200")
    }

    @Test @Config(qualifiers = "zh-rCN-w592dp-h320dp-land-mdpi")
    fun experimentalSpeedModeFits() {
        screen(accelerometerMode = true, fontScale = 2f)
        assertFixedDashboard(accelerometerMode = true)
        capture("fixed_experimental_592x320_font200")
    }

    @Test fun settingsStillPermitApiInputAndScrolling() {
        screen()
        compose.onNodeWithTag("open_settings").performClick()
        compose.onNodeWithTag("weather_host").performScrollTo().assertIsDisplayed()
        capture("settings_landscape_800x360", "settings")
        compose.onNodeWithTag("weather_key").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("save_weather").performScrollTo().assertIsDisplayed()
        capture("settings_weather_800x360", "settings")
    }
}
