package com.example.cyclingterminal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class RideSymbol { Bike, Settings, Back, Sun, Moon, Refresh, Clock, Compass, Weather, Wind, Rain, Check, Eye, EyeOff, Alert, Signal, Key }

/** Small code-native line icons, drawn in density-independent coordinates. */
@Composable
fun RideIcon(
    symbol: RideSymbol,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    description: String? = null,
) {
    Canvas(modifier.size(24.dp).semantics { if (description != null) contentDescription = description }) {
        val stroke = Stroke(width = 1.8f, cap = StrokeCap.Round)
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(tint, Offset(x1, y1), Offset(x2, y2), 1.8f, StrokeCap.Round)
            fun circle(x: Float, y: Float, r: Float) = drawCircle(tint, r, Offset(x, y), style = stroke)
            fun path(vararg coordinates: Float) {
                val p = Path().apply {
                    moveTo(coordinates[0], coordinates[1])
                    for (i in 2 until coordinates.size step 2) lineTo(coordinates[i], coordinates[i + 1])
                }
                drawPath(p, tint, style = stroke)
            }
            when (symbol) {
                RideSymbol.Bike -> {
                    circle(5f, 16f, 4f); circle(19f, 16f, 4f)
                    path(5f, 16f, 9f, 8f, 14f, 16f, 5f, 16f)
                    path(9f, 8f, 16f, 8f, 19f, 16f)
                    path(15f, 4f, 17f, 4f, 16f, 8f, 14f, 16f)
                    line(7f, 5f, 11f, 5f); line(9f, 5f, 9f, 8f)
                }
                RideSymbol.Settings -> {
                    line(4f, 6f, 20f, 6f); line(4f, 12f, 20f, 12f); line(4f, 18f, 20f, 18f)
                    drawCircle(tint, 2.8f, Offset(9f, 6f)); drawCircle(tint, 2.8f, Offset(16f, 12f)); drawCircle(tint, 2.8f, Offset(8f, 18f))
                }
                RideSymbol.Back -> { path(13f, 5f, 6f, 12f, 13f, 19f); line(6f, 12f, 21f, 12f) }
                RideSymbol.Sun -> {
                    circle(12f, 12f, 4f)
                    for (i in 0..7) {
                        val a = Math.PI * i / 4
                        line(12f + 7f * kotlin.math.cos(a).toFloat(), 12f + 7f * kotlin.math.sin(a).toFloat(),
                            12f + 9.5f * kotlin.math.cos(a).toFloat(), 12f + 9.5f * kotlin.math.sin(a).toFloat())
                    }
                }
                RideSymbol.Moon -> {
                    val p = Path().apply {
                        moveTo(18f, 16f); cubicTo(8f, 19f, 5f, 9f, 10f, 3f)
                        cubicTo(-3f, 6f, 2f, 25f, 16f, 20f); cubicTo(18f, 19f, 19f, 17f, 20f, 15f)
                    }
                    drawPath(p, tint, style = stroke)
                }
                RideSymbol.Refresh -> {
                    drawArc(tint, 40f, 285f, false, Offset(4f, 4f), Size(16f, 16f), style = stroke)
                    path(20f, 3f, 20f, 9f, 14f, 9f)
                }
                RideSymbol.Clock -> { circle(12f, 12f, 9f); path(12f, 6f, 12f, 12f, 16f, 14f) }
                RideSymbol.Compass -> {
                    circle(12f, 12f, 9f); path(9f, 9f, 17f, 7f, 15f, 15f, 7f, 17f, 9f, 9f); line(9f, 9f, 15f, 15f)
                }
                RideSymbol.Weather -> {
                    circle(8f, 8f, 4f); line(8f, 1f, 8f, 2f); line(1f, 8f, 2f, 8f); line(3f, 3f, 4f, 4f)
                    val p = Path().apply {
                        moveTo(6f, 19f); cubicTo(1f, 19f, 2f, 12f, 7f, 13f)
                        cubicTo(8f, 5f, 19f, 6f, 19f, 13f); cubicTo(24f, 14f, 22f, 19f, 19f, 19f); close()
                    }
                    drawPath(p, tint, style = stroke)
                }
                RideSymbol.Wind -> {
                    line(2f, 8f, 15f, 8f); drawArc(tint, 180f, 270f, false, Offset(13f, 2f), Size(6f, 6f), style = stroke)
                    line(2f, 12f, 19f, 12f); line(2f, 16f, 11f, 16f)
                    drawArc(tint, 270f, 270f, false, Offset(9f, 16f), Size(6f, 6f), style = stroke)
                }
                RideSymbol.Rain -> {
                    val p = Path().apply { moveTo(12f, 2f); cubicTo(9f, 7f, 4f, 11f, 5f, 16f); cubicTo(7f, 24f, 19f, 23f, 19f, 15f); cubicTo(19f, 11f, 15f, 7f, 12f, 2f) }
                    drawPath(p, tint, style = stroke); path(9f, 16f, 10f, 18f, 12f, 19f)
                }
                RideSymbol.Check -> path(4f, 12f, 9f, 17f, 20f, 6f)
                RideSymbol.Eye, RideSymbol.EyeOff -> {
                    val p = Path().apply { moveTo(2f, 12f); quadraticTo(12f, -1f, 22f, 12f); quadraticTo(12f, 25f, 2f, 12f) }
                    drawPath(p, tint, style = stroke); circle(12f, 12f, 3f)
                    if (symbol == RideSymbol.EyeOff) line(3f, 3f, 21f, 21f)
                }
                RideSymbol.Alert -> {
                    path(12f, 2f, 23f, 21f, 1f, 21f, 12f, 2f); line(12f, 9f, 12f, 14f)
                    drawCircle(tint, 1f, Offset(12f, 17.5f))
                }
                RideSymbol.Signal -> for (i in 0..3) line(4f + i * 5, 20f, 4f + i * 5, 16f - i * 4)
                RideSymbol.Key -> { circle(8f, 8f, 5f); line(12f, 12f, 21f, 21f); path(16f, 16f, 19f, 13f); path(19f, 19f, 22f, 16f) }
            }
        }
    }
}
