package br.imd.ufrn.presentation.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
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
        primary = Color(0xFFCFBCFF),
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF50388F),
        onPrimaryContainer = Color(0xFFEADDFF),
        secondary = Color(0xFFCDBDFF),
        onSecondary = Color(0xFF33265D),
        secondaryContainer = Color(0xFF4B3D75),
        onSecondaryContainer = Color(0xFFE9DDFF),
        tertiary = Color(0xFF72DDB9),
        onTertiary = Color(0xFF00382A),
        tertiaryContainer = Color(0xFF17513F),
        onTertiaryContainer = Color(0xFF8FF6D3),
        // Fundo mais escuro que os cartões (surface), para eles não sumirem na tela.
        background = Color(0xFF121016),
        onBackground = Color(0xFFEAE0EC),
        surface = Color(0xFF1F1B24),
        onSurface = Color(0xFFEAE0EC),
        surfaceVariant = Color(0xFF3A3540),
        onSurfaceVariant = Color(0xFFCDC4CF),
        outline = Color(0xFF968E99),
        outlineVariant = Color(0xFF4A454E),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        surfaceTint = Color(0xFFCFBCFF),
    )

/** Tema atual e como trocá-lo; `null` em testes e previews (o botão de tema some). */
data class ControleDeTema(
    val escuro: Boolean,
    val alternar: () -> Unit,
)

val LocalControleDeTema = staticCompositionLocalOf<ControleDeTema?> { null }

@Composable
fun CapitularTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val cores = if (darkTheme) capitularDarkColors else capitularColors
    MaterialTheme(colorScheme = cores) {
        // Sem isto, textos fora de um Surface/Scaffold saem pretos (o padrão do Compose)
        // e ficam ilegíveis no tema escuro.
        CompositionLocalProvider(LocalContentColor provides cores.onBackground, content = content)
    }
}
