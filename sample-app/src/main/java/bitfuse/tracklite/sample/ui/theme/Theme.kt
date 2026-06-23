package bitfuse.tracklite.sample.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Sky,
    onPrimary = Color.White,
    primaryContainer = PaleSky,
    onPrimaryContainer = Ink,
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFF8FAFC),
    onSurface = Ink,
    surfaceContainer = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF93B4FF),
    primaryContainer = Color(0xFF193A72),
    background = Night,
    surface = Night,
    surfaceContainer = NightSurface,
)

@Composable
internal fun TrackLiteSampleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
