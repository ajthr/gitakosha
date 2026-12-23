// Generated from design/tokens.json by scripts/generate_theme.py.
package org.gitakosha.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val lightScheme = lightColorScheme(
    primary = Color(0xFF9A5B13),
    onPrimary = Color(0xFFFAF7F2),
    primaryContainer = Color(0xFFF5EBD9),
    onPrimaryContainer = Color(0xFF6E3F09),
    background = Color(0xFFFAF7F2),
    surface = Color(0xFFFAF7F2),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF3EEE5),
    surfaceVariant = Color(0xFFF3EEE5),
    onBackground = Color(0xFF1F1D1A),
    onSurface = Color(0xFF1F1D1A),
    onSurfaceVariant = Color(0xFF5A544C),
    outline = Color(0xFFE3DBCE),
)

private val darkScheme = darkColorScheme(
    primary = Color(0xFFD89B49),
    onPrimary = Color(0xFF161411),
    primaryContainer = Color(0xFF312516),
    onPrimaryContainer = Color(0xFFF2C278),
    background = Color(0xFF161411),
    surface = Color(0xFF161411),
    surfaceContainer = Color(0xFF201D19),
    surfaceContainerHigh = Color(0xFF29251F),
    surfaceVariant = Color(0xFF29251F),
    onBackground = Color(0xFFF0EADF),
    onSurface = Color(0xFFF0EADF),
    onSurfaceVariant = Color(0xFFC2B9AA),
    outline = Color(0xFF3A342B),
)

private val gitaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun GitakoshaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        shapes = gitaShapes,
        content = content,
    )
}
