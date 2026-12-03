package com.example.cyclingterminal

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.cyclingterminal.ui.CyclingScreen
import com.example.cyclingterminal.ui.CyclingTerminalTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CyclingViewModel by viewModels()
    private var preciseLocationGranted by mutableStateOf(false)
    private var locationServiceEnabled by mutableStateOf(true)
    private val displayManager by lazy { getSystemService(DISPLAY_SERVICE) as DisplayManager }
    private val permissionPreferences by lazy { getSharedPreferences("permission_state", MODE_PRIVATE) }

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        updateLocationAvailability()
        viewModel.start()
    }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) { updateDisplayRotation() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A handlebar instrument stays landscape; the sensor chooses either side.
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        updateDisplayRotation()
        updateLocationAvailability()
        hideSystemBars()
        setContent {
            val time by viewModel.time.collectAsState()
            val gps by viewModel.gps.collectAsState()
            val heading by viewModel.heading.collectAsState()
            val rideSeconds by viewModel.rideSeconds.collectAsState()
            val wind by viewModel.wind.collectAsState()
            val brakeAlert by viewModel.brakeAlert.collectAsState()
            val weatherAlert by viewModel.weatherAlert.collectAsState()
            val signalLevel by viewModel.signalLevel.collectAsState()
            val networkKind by viewModel.networkKind.collectAsState()
            val accelData by viewModel.accelData.collectAsState()
            val accelSpeedMps by viewModel.accelSpeedMps.collectAsState()
            val settings by viewModel.settings.collectAsState()
            val weatherStatus by viewModel.weatherStatus.collectAsState()
            val weatherTestStatus by viewModel.weatherTestStatus.collectAsState()
            CyclingTerminalTheme(darkTheme = settings.darkMode) {
                CyclingScreen(
                    time, gps, heading, rideSeconds, wind, brakeAlert, weatherAlert,
                    signalLevel, networkKind, accelData, accelSpeedMps, settings,
                    onResetRideTimer = viewModel::resetRideTimer,
                    onUpdateSettings = viewModel::updateSettings,
                    onAcknowledgeWeatherAlert = viewModel::acknowledgeWeatherAlert,
                    weatherStatus = weatherStatus,
                    weatherTestStatus = weatherTestStatus,
                    onSaveWeatherConfiguration = { host, key, city -> viewModel.saveWeatherConfiguration(host, key, city) },
                    onTestWeatherConnection = viewModel::testWeatherConnection,
                    onClearWeatherConnectionTest = viewModel::clearWeatherConnectionTest,
                    onRefreshWeather = viewModel::refreshWeather,
                    locationPermissionGranted = preciseLocationGranted,
                    locationServiceEnabled = locationServiceEnabled,
                    onRequestLocationPermission = ::requestLocationPermission,
                    onOpenLocationSettings = { startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                )
            }
        }
        if (!preciseLocationGranted && !permissionPreferences.getBoolean("requested", false)) {
            requestLocationPermission()
        } else viewModel.start()
    }

    override fun onResume() {
        super.onResume()
        displayManager.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        updateDisplayRotation()
        updateLocationAvailability()
        viewModel.start()
        hideSystemBars()
    }

    override fun onPause() {
        displayManager.unregisterDisplayListener(displayListener)
        super.onPause()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateDisplayRotation()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            updateDisplayRotation()
            updateLocationAvailability()
            hideSystemBars()
        }
    }

    private fun updateDisplayRotation() {
        // The Activity context may not have a display yet during onCreate.
        // Prefer the attached window, then the legacy display service as a safe fallback.
        val rotation = window.decorView.display?.rotation ?: runCatching {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.rotation
        }.getOrNull()
        viewModel.updateDisplayRotation(rotation ?: Surface.ROTATION_0)
    }

    private fun updateLocationAvailability() {
        preciseLocationGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        locationServiceEnabled = LocationManagerCompat.isLocationEnabled(getSystemService(LOCATION_SERVICE) as LocationManager)
    }

    private fun requestLocationPermission() {
        if (preciseLocationGranted) { viewModel.start(); return }
        if (permissionPreferences.getBoolean("requested", false) &&
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            return
        }
        permissionPreferences.edit().putBoolean("requested", true).apply()
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    /** Edge swipes temporarily reveal system controls; the dashboard respects real safe insets. */
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
