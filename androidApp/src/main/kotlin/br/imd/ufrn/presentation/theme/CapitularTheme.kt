package br.imd.ufrn.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color

val CapitularPrimary = Color(0xFF6D4AFF)
val CapitularDeepPurple = Color(0xFF3B245F)
val CapitularViolet = Color(0xFF8B5CF6)
val CapitularLavender = Color(0xFFEDE7FF)
val CapitularLavenderStrong = Color(0xFFDFD4FF)
val CapitularBackground = Color(0xFFFAF8FF)
val CapitularSurface = Color(0xFFFFFFFF)
val CapitularSurfaceVariant = Color(0xFFF4F0F8)
val CapitularTextPrimary = Color(0xFF211A2C)
val CapitularTextSecondary = Color(0xFF6F6878)
val CapitularOutline = Color(0xFF9B92A6)
val CapitularOutlineVariant = Color(0xFFE6E0EA)
val CapitularSuccess = Color(0xFF48A987)
val CapitularSuccessContainer = Color(0xFFE8F6F1)
val CapitularCoral = Color(0xFFF28C82)
val CapitularWarmYellow = Color(0xFFF4C95D)
val CapitularError = Color(0xFFC95462)
val CapitularErrorContainer = Color(0xFFFBE9EC)

private val capitularColors =
    lightColorScheme(
        primary = CapitularPrimary,
        onPrimary = CapitularSurface,
        primaryContainer = CapitularLavender,
        onPrimaryContainer = CapitularDeepPurple,
        secondary = CapitularViolet,
        onSecondary = CapitularSurface,
        secondaryContainer = CapitularLavenderStrong,
        onSecondaryContainer = CapitularDeepPurple,
        tertiary = CapitularSuccess,
        onTertiary = CapitularSurface,
        tertiaryContainer = CapitularSuccessContainer,
        onTertiaryContainer = Color(0xFF205A49),
        background = CapitularBackground,
        onBackground = CapitularTextPrimary,
        surface = CapitularSurface,
        onSurface = CapitularTextPrimary,
        surfaceVariant = CapitularSurfaceVariant,
        onSurfaceVariant = CapitularTextSecondary,
        outline = CapitularOutline,
        outlineVariant = CapitularOutlineVariant,
        error = CapitularError,
        onError = CapitularSurface,
        errorContainer = CapitularErrorContainer,
        onErrorContainer = Color(0xFF5B1521),
        surfaceTint = CapitularPrimary,
    )

private val capitularDarkColors =
    darkColorScheme(
        primary = Color(0xFFBCA7FF),
        onPrimary = Color(0xFF251447),
        primaryContainer = Color(0xFF302443),
        onPrimaryContainer = Color(0xFFE8DEFF),
        secondary = Color(0xFFCABAE3),
        onSecondary = Color(0xFF2D2338),
        secondaryContainer = Color(0xFF292330),
        onSecondaryContainer = Color(0xFFE8DEEF),
        tertiary = Color(0xFF7ED6B5),
        onTertiary = Color(0xFF07382A),
        tertiaryContainer = Color(0xFF17372E),
        onTertiaryContainer = Color(0xFFA0EBD0),
        background = Color(0xFF100D14),
        onBackground = Color(0xFFECE5EF),
        surface = Color(0xFF1A161F),
        onSurface = Color(0xFFECE5EF),
        surfaceVariant = Color(0xFF27212E),
        onSurfaceVariant = Color(0xFFCFC6D4),
        outline = Color(0xFF8A808F),
        outlineVariant = Color(0xFF3C3443),
        error = Color(0xFFFFB3B8),
        onError = Color(0xFF680012),
        errorContainer = Color(0xFF4B2028),
        onErrorContainer = Color(0xFFFFDADC),
        surfaceTint = Color(0xFFBCA7FF),
    )

@Composable
fun CapitularTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) capitularDarkColors else capitularColors,
        content = content,
    )
}
