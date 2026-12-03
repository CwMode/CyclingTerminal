package com.example.cyclingterminal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.Locale

/** Shared presentation helpers; the dashboard itself is implemented in FixedDashboard. */
@Composable
internal fun StatusPill(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
    background: Color = MaterialTheme.colorScheme.primaryContainer,
    symbol: RideSymbol? = null,
    modifier: Modifier = Modifier,
) {
    Surface(modifier, color = background, contentColor = color, shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (symbol != null) RideIcon(symbol, Modifier.size(15.dp), color)
            else Box(Modifier.size(6.dp).background(color, CircleShape))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun CardHeading(symbol: RideSymbol, title: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        RideIcon(symbol, Modifier.size(20.dp), MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

internal fun decimal(number: Float, places: Int = 1): String = String.format(Locale.US, "%.${places}f", number)
fun bearingToCardinal(deg: Float): String {
    if (!deg.isFinite()) return "—"
    val normalized = ((deg % 360f) + 360f) % 360f
    return arrayOf("北", "东北", "东", "东南", "南", "西南", "西", "西北")[((normalized + 22.5f) / 45f).toInt() % 8]
}
fun formatElapsed(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    return String.format(Locale.US, "%02d:%02d:%02d", safe / 3600, safe % 3600 / 60, safe % 60)
}
