package org.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.example.R

/**
 * Палитра ФиксПро из макета Figma (светлая и тёмная темы).
 * Имена — по роли, а не по цвету, чтобы экраны не зависели от темы.
 */
@Immutable
data class FixColors(
    val background: Color,
    /** Карточки, поля ввода, неактивные чипы. */
    val surface: Color,
    /** Серые плашки: строки настроек, прогресс, кнопка «Поиск». */
    val surfaceMuted: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    /** Ссылки, активная вкладка, иконка ячейки. */
    val link: Color,
    val primaryContainer: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val isDark: Boolean,
)

val LightFixColors = FixColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF4F4F4),
    text = Color(0xFF2A2D30),
    textSecondary = Color(0xFF5F6368),
    textTertiary = Color(0xFFAEB1B7),
    border = Color(0xFFE5E7EA),
    primary = Color(0xFF1DAFF7),
    onPrimary = Color(0xFFFFFFFF),
    link = Color(0xFF0E8FD0),
    primaryContainer = Color(0xFFD6F1FD),
    success = Color(0xFF2FB671),
    successContainer = Color(0xFFE6F7EE),
    warning = Color(0xFFFF8A3D),
    warningContainer = Color(0xFFFFF1E6),
    danger = Color(0xFFE5484D),
    dangerContainer = Color(0xFFFDECEC),
    isDark = false,
)

val DarkFixColors = FixColors(
    background = Color(0xFF101218),
    surface = Color(0xFF242831),
    surfaceMuted = Color(0xFF1A1D25),
    text = Color(0xFFF2F4F7),
    textSecondary = Color(0xFFA3A9B3),
    textTertiary = Color(0xFF6B7280),
    border = Color(0xFF2E333D),
    primary = Color(0xFF1DAFF7),
    onPrimary = Color(0xFFFFFFFF),
    link = Color(0xFF4FC4FA),
    primaryContainer = Color(0xFF12303F),
    success = Color(0xFF4AD08A),
    successContainer = Color(0xFF123222),
    warning = Color(0xFFFFA05C),
    warningContainer = Color(0xFF3A2616),
    danger = Color(0xFFFF6369),
    dangerContainer = Color(0xFF3A1A1C),
    isDark = true,
)

val Golos = FontFamily(
    Font(R.font.golos_text_regular, FontWeight.Normal),
    Font(R.font.golos_text_medium, FontWeight.Medium),
    Font(R.font.golos_text_semibold, FontWeight.SemiBold),
)

/** Текстовые стили макета: размер / межстрочный интервал. */
object FixType {
    val title = TextStyle(fontFamily = Golos, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp)
    val heading = TextStyle(fontFamily = Golos, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp)
    val subtitle = TextStyle(fontFamily = Golos, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyMedium = TextStyle(fontFamily = Golos, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp)
    val body = TextStyle(fontFamily = Golos, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp)
    val buttonSmall = TextStyle(fontFamily = Golos, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp)
    val captionMedium = TextStyle(fontFamily = Golos, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val caption = TextStyle(fontFamily = Golos, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
}

/** Режим темы из настроек: «Светлая», «Тёмная», «Системная». */
enum class ThemeMode(val value: String, val label: String) {
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная"),
    SYSTEM("system", "Системная");

    companion object {
        fun from(value: String?): ThemeMode = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

val LocalFixColors = staticCompositionLocalOf { LightFixColors }

/** Короткий доступ к палитре: `Fix.colors.primary`. */
object Fix {
    val colors: FixColors
        @Composable get() = LocalFixColors.current
}

@Composable
fun MobileAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkFixColors else LightFixColors

    // Material-схема нужна для системных компонентов (меню, индикаторы, диалоги).
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.primary, onPrimary = colors.onPrimary,
            background = colors.background, onBackground = colors.text,
            surface = colors.surface, onSurface = colors.text,
            surfaceVariant = colors.surfaceMuted, onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surface, outline = colors.border,
            error = colors.danger, errorContainer = colors.dangerContainer,
        )
    } else {
        lightColorScheme(
            primary = colors.primary, onPrimary = colors.onPrimary,
            background = colors.background, onBackground = colors.text,
            surface = colors.surface, onSurface = colors.text,
            surfaceVariant = colors.surfaceMuted, onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surface, outline = colors.border,
            error = colors.danger, errorContainer = colors.dangerContainer,
        )
    }
    val base = Typography()
    val typography = Typography(
        bodyLarge = base.bodyLarge.copy(fontFamily = Golos),
        bodyMedium = FixType.body,
        bodySmall = FixType.caption,
        labelLarge = FixType.bodyMedium,
        labelMedium = FixType.captionMedium,
        titleMedium = FixType.subtitle,
    )

    CompositionLocalProvider(LocalFixColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
