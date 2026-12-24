package connect.kotlin.glucoafya.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = SlateSurface,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = TealPrimaryDark,
    onSecondary = SlateSurface,
    background = SlateBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSubtle,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder
)

@Composable
fun GlucoAfyaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
