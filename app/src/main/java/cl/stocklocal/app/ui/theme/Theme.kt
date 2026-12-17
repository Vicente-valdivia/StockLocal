package cl.stocklocal.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF0F766E)
val TealDark = Color(0xFF115E59)
val TealContainer = Color(0xFFCCFBF1)
val Amber = Color(0xFFF59E0B)
val AmberContainer = Color(0xFFFEF3C7)
val Danger = Color(0xFFDC2626)
val DangerContainer = Color(0xFFFEE2E2)
val Success = Color(0xFF15803D)
val SuccessContainer = Color(0xFFDCFCE7)
val Info = Color(0xFF1D4ED8)
val InfoContainer = Color(0xFFDBEAFE)
val Surface0 = Color(0xFFF5F7F6)

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealDark,
    secondary = Amber,
    onSecondary = Color(0xFF1F1300),
    secondaryContainer = AmberContainer,
    onSecondaryContainer = Color(0xFF3B2500),
    error = Danger,
    errorContainer = DangerContainer,
    background = Surface0,
    surface = Color.White,
    surfaceVariant = Color(0xFFE6ECEA),
    onSurfaceVariant = Color(0xFF3F4947)
)

@Composable
fun StockLocalTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
