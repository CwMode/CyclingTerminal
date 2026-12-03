package com.example.cyclingterminal.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.cyclingterminal.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** Exercise user actions across the redesigned screen's callback boundary. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "zh-rCN-w800dp-h360dp-land-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
class CyclingScreenInteractionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val settings = mutableStateOf(AppSettings())
    private val brake = mutableStateOf(false)
    private val alert = mutableStateOf<WeatherAlert?>(null)
    private var resets = 0
    private var acknowledgements = 0
    private var saved: Triple<String, String, String>? = null
    private var tested: Triple<String, String, String>? = null

    private fun screen() {
        compose.setContent {
            CyclingTerminalTheme {
                CyclingScreen(
                    time = TimeInfo("08:42:16", "2026年12月3日", "星期四"),
                    gps = GpsData(hasFix = true, speedMps = 5f),
                    heading = 36f, rideSeconds = 5025, wind = WindData(),
                    brakeAlert = brake.value, weatherAlert = alert.value,
                    signalLevel = 3, networkKind = NetworkKind.WIFI,
                    accelData = AccelData(), accelSpeedMps = 0f,
                    settings = settings.value,
                    onResetRideTimer = { resets++ },
                    onUpdateSettings = { settings.value = it(settings.value) },
                    onAcknowledgeWeatherAlert = { acknowledgements++; alert.value = null },
                    onSaveWeatherConfiguration = { host, key, city ->
                        saved = Triple(host, key, city)
                        settings.value = settings.value.copy(weatherApiHost = host, weatherApiKey = key, cityName = city)
                        null
                    },
                    onTestWeatherConnection = { host, key, city -> tested = Triple(host, key, city) },
                )
            }
        }
    }

    @Test fun weatherDraftsReachTestAndSaveWithoutSavingEachKeystroke() {
        screen()
        compose.onNodeWithTag("open_settings").performClick()
        compose.onNodeWithTag("weather_host").performScrollTo().performTextReplacement("demo.qweatherapi.com")
        compose.onNodeWithTag("weather_key").performScrollTo().performTextReplacement("synthetic-key")
        compose.onNodeWithTag("weather_city").performScrollTo().performTextReplacement("北京")
        assertNull(saved)
        compose.onNodeWithTag("test_weather").performScrollTo().performClick()
        assertEquals(Triple("demo.qweatherapi.com", "synthetic-key", "北京"), tested)
        assertNull(saved)
        compose.onNodeWithTag("save_weather").performScrollTo().performClick()
        assertEquals(tested, saved)
        compose.onNodeWithTag("close_settings").performClick()
        compose.onNodeWithTag("dashboard").assertIsDisplayed()
    }

    @Test fun resetTimerIsStillReachableAndInvokesOriginalAction() {
        screen()
        compose.onNodeWithTag("reset_timer").assertIsDisplayed().performClick()
        assertEquals(1, resets)
    }

    @Test fun leavingUnsavedWeatherDraftRequiresAnExplicitDiscardAction() {
        screen()
        compose.onNodeWithTag("open_settings").performClick()
        compose.onNodeWithTag("weather_host").performScrollTo().performTextReplacement("draft.qweatherapi.com")
        compose.onNodeWithTag("close_settings").performClick()
        compose.onNodeWithText("放弃并返回").assertIsDisplayed().performClick()
        compose.onNodeWithTag("dashboard").assertIsDisplayed()
        assertNull(saved)
        compose.onNodeWithTag("open_settings").performClick()
        assertEquals("", compose.onNodeWithTag("weather_host").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    @Test fun brakeWarningTakesPriorityAndWeatherStillNeedsAcknowledgement() {
        brake.value = true
        alert.value = WeatherAlert(id = "test-alert", headline = "大风黄色预警", description = "这是测试预警原文。", instruction = "这是测试防御指引。")
        screen()
        compose.onNodeWithTag("brake_alert").assertIsDisplayed()
        compose.onNodeWithTag("weather_alert").assertDoesNotExist()
        compose.runOnIdle { brake.value = false }
        compose.onNodeWithTag("weather_alert").assertIsDisplayed()
        compose.onNodeWithText("这是测试预警原文。").assertIsDisplayed()
        compose.onNodeWithTag("acknowledge_weather_alert").performClick()
        assertEquals(1, acknowledgements)
        compose.onNodeWithTag("weather_alert").assertDoesNotExist()
    }
}
