package com.example.cyclingterminal

import android.hardware.SensorManager
import android.view.Surface

/** Android 的传感器坐标始终以设备自然方向为准，需要转换到当前屏幕方向。 */
internal object ScreenRotation {
    fun axes(rotation: Int): Pair<Int, Int> = when (rotation) {
        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
        else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
    }

    /**
     * 当前屏幕顶部对应的前进轴，与罗盘 remap 后的 Y 轴保持一致。
     * remap 的 X/Y 参数描述“原坐标轴对应的新轴”，并非反过来。
     * ROTATION_90 的 (Y, -X) 表示原 +X 映射为屏幕 +Y，所以这里使用 +x。
     * AOSP SensorManager.remapCoordinateSystem 的文档给出了同一 ROTATION_90 罗盘示例。
     */
    fun forwardAcceleration(rotation: Int, x: Float, y: Float): Float = when (rotation) {
        Surface.ROTATION_90 -> x
        Surface.ROTATION_180 -> -y
        Surface.ROTATION_270 -> -x
        else -> y
    }
}
