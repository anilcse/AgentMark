package ai.gruha.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors =
    lightColorScheme(
        primary = GruhaGreen,
        onPrimary = GruhaOnGreen,
        primaryContainer = GruhaGreenLight,
        secondary = GruhaEarth,
        surface = GruhaSurface,
    )

private val DarkColors =
    darkColorScheme(
        primary = GruhaGreenLight,
        onPrimary = GruhaOnGreen,
        primaryContainer = GruhaGreen,
        secondary = GruhaEarth,
    )

@Composable
fun GruhaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val ctx = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            }
            darkTheme -> DarkColors
            else -> LightColors
        }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GruhaTypography,
        content = content,
    )
}
