package az.elmnas.mykids.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Стиль MyWallet («Банковский»): тёмный фон, синие карточки, лавандовые кнопки сохранения. */
val BrandBlue = Color(0xFF3D55D0)
val Lavender = Color(0xFFB4C0FF)

private val DarkScheme: ColorScheme = darkColorScheme(
    primary = Lavender,
    onPrimary = Color(0xFF101418),
    primaryContainer = BrandBlue,
    onPrimaryContainer = Color.White,
    secondary = Lavender,
    onSecondary = Color(0xFF101418),
    secondaryContainer = Color(0xFF2A3763),
    onSecondaryContainer = Color(0xFFE4E9FF),
    tertiary = Lavender,
    onTertiary = Color(0xFF101418),
    background = Color(0xFF101418),
    onBackground = Color(0xFFE6E9F2),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFE6E9F2),
    surfaceVariant = Color(0xFF262E40),
    onSurfaceVariant = Color(0xFF9AA3B8),
    surfaceTint = Lavender,
    outline = Color(0xFF7F8AA3),
    outlineVariant = Color(0xFF262E40),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF5A1F24),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceDim = Color(0xFF101418),
    surfaceBright = Color(0xFF222A40),
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF1B2234),
    surfaceContainer = Color(0xFF161B26),
    surfaceContainerHigh = Color(0xFF1F2740),
    surfaceContainerHighest = Color(0xFF1B2234),
)

private val LightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2F49C2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2F49C2),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF2F49C2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E9FC),
    onSecondaryContainer = Color(0xFF14204F),
    tertiary = Color(0xFF2F49C2),
    onTertiary = Color.White,
    background = Color(0xFFF3F5FA),
    onBackground = Color(0xFF121826),
    surface = Color(0xFFF3F5FA),
    onSurface = Color(0xFF121826),
    surfaceVariant = Color(0xFFE2E6EF),
    onSurfaceVariant = Color(0xFF5B6478),
    surfaceTint = Color(0xFF2F49C2),
    outline = Color(0xFF7A8398),
    outlineVariant = Color(0xFFE2E6EF),
    error = Color(0xFFC2362F),
    onError = Color.White,
    errorContainer = Color(0xFFFBE4E2),
    onErrorContainer = Color(0xFF5A1310),
    surfaceDim = Color(0xFFE6E9F1),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
)

@Composable
fun KidsTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}

@Composable
fun isDarkUi(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Цвета статусов: различаются и оттенком, и светлотой. */
object StatusColors {
    @Composable fun done() = if (isDarkUi()) Color(0xFF8FE0B0) else Color(0xFF1E7A48)
    @Composable fun doneBg() = if (isDarkUi()) Color(0xFF1D3A2B) else Color(0xFFDDF3E6)
    @Composable fun overdue() = if (isDarkUi()) Color(0xFFFFB27A) else Color(0xFFB04A0A)
    @Composable fun overdueBg() = if (isDarkUi()) Color(0xFF4A3020) else Color(0xFFFCE7D8)
    @Composable fun soon() = if (isDarkUi()) Lavender else Color(0xFF2F49C2)
    @Composable fun soonBg() = if (isDarkUi()) Color(0xFF26315A) else Color(0xFFE3E9FC)
    @Composable fun planned() = MaterialTheme.colorScheme.onSurfaceVariant
    @Composable fun plannedBg() = if (isDarkUi()) Color(0xFF232A38) else Color(0xFFE8EBF2)
}
