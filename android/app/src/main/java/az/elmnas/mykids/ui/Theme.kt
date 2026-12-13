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
val BrandBlue = Color(0xFF3D55CC)
val Lavender = Color(0xFFAFC1FF)

private fun darkScheme(
    background: Long, card: Long, bar: Long, dialog: Long,
    primary: Long, onPrimary: Long, primaryContainer: Long, onPrimaryContainer: Long,
    secondaryContainer: Long, onSecondaryContainer: Long,
    text: Long, muted: Long, outline: Long, line: Long,
): ColorScheme = darkColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(primary),
    onSecondary = Color(onPrimary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(primary),
    onTertiary = Color(onPrimary),
    tertiaryContainer = Color(secondaryContainer),
    onTertiaryContainer = Color(onSecondaryContainer),
    background = Color(background),
    onBackground = Color(text),
    surface = Color(background),
    onSurface = Color(text),
    surfaceVariant = Color(line),
    onSurfaceVariant = Color(muted),
    surfaceTint = Color(primary),
    outline = Color(outline),
    outlineVariant = Color(line),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF5A1F24),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceDim = Color(background),
    surfaceBright = Color(dialog),
    surfaceContainerLowest = Color(background),
    surfaceContainerLow = Color(card),
    surfaceContainer = Color(bar),
    surfaceContainerHigh = Color(dialog),
    surfaceContainerHighest = Color(card),
)

/** Те же цвета, что у «Банковского» оформления MyWallet. */
private val DarkScheme = darkScheme(
    background = 0xFF0E1320, card = 0xFF182036, bar = 0xFF0B101C, dialog = 0xFF1B2440,
    primary = 0xFFAFC1FF, onPrimary = 0xFF0E1A4A, primaryContainer = 0xFF3D55CC, onPrimaryContainer = 0xFFFFFFFF,
    secondaryContainer = 0xFF2A3763, onSecondaryContainer = 0xFFE4E9FF,
    text = 0xFFF3F5FA, muted = 0xFFA3ADC2, outline = 0xFF8490AA, line = 0xFF263050,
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
    tertiaryContainer = Color(0xFFE3E9FC),
    onTertiaryContainer = Color(0xFF14204F),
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

/** Скругления как в MyWallet. */
private fun shapesOf(small: Int, medium: Int, large: Int) = Shapes(
    extraSmall = RoundedCornerShape((small / 2).dp),
    small = RoundedCornerShape(small.dp),
    medium = RoundedCornerShape(medium.dp),
    large = RoundedCornerShape(large.dp),
    extraLarge = RoundedCornerShape((large + 4).dp),
)

@Composable
fun KidsTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        shapes = shapesOf(12, 18, 24),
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
