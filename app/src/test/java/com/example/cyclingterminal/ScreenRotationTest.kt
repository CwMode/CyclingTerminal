package com.example.cyclingterminal

import android.hardware.SensorManager
import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Compare our forward axis with Android's real matrix transform, not a copied lookup table. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreenRotationTest {
    private val rotations = listOf(Surface.ROTATION_0, Surface.ROTATION_90, Surface.ROTATION_180, Surface.ROTATION_270)
    private val identity = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

    @Test fun accelerationUsesTheSameForwardAxisAsAndroidCompassRemapping() {
        val acceleration = floatArrayOf(2.75f, -6.125f, 0.7f)
        rotations.forEach { rotation ->
            val (axisX, axisY) = ScreenRotation.axes(rotation)
            val remapped = FloatArray(9)
            assertTrue(SensorManager.remapCoordinateSystem(identity, axisX, axisY, remapped))
            // Column Y is the screen's forward basis vector in the original coordinates.
            val expected = remapped[1] * acceleration[0] + remapped[4] * acceleration[1] + remapped[7] * acceleration[2]
            assertEquals("rotation=$rotation", expected,
                ScreenRotation.forwardAcceleration(rotation, acceleration[0], acceleration[1]), 0.0001f)
        }
    }

    @Test fun compassOrientationFollowsAllFourDisplayQuarterTurns() {
        rotations.forEachIndexed { quarterTurn, rotation ->
            val (axisX, axisY) = ScreenRotation.axes(rotation)
            val remapped = FloatArray(9)
            assertTrue(SensorManager.remapCoordinateSystem(identity, axisX, axisY, remapped))
            val orientation = SensorManager.getOrientation(remapped, FloatArray(3))
            val degrees = (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
            assertEquals("rotation=$rotation", quarterTurn * 90.0, degrees, 0.001)
        }
    }
}
