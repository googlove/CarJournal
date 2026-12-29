package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF0C3654),
    onPrimaryContainer = Color(0xFFC8ECFF),
    secondary = WarmAmber,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = Color(0xFF3E2E07),
    onSecondaryContainer = Color(0xFFFFE59E),
    tertiary = EmeraldOk,
    onTertiary = Color(0xFF002114),
    tertiaryContainer = Color(0xFF0A3828),
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = CoralAlert,
    onError = Color(0xFF2D0606),
    errorContainer = Color(0xFF4C1414),
    onErrorContainer = Color(0xFFFECACA),
    background = ObsidianBg,
    onBackground = Color(0xFFF1F5F9),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E293B),
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = Color(0xFF072644),
    secondary = DeepAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberLightContainer,
    onSecondaryContainer = Color(0xFF452300),
    tertiary = EmeraldDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = AlabasterBg,
    onBackground = SlateInk,
    surface = PureSurface,
    onSurface = SlateInk,
    surfaceVariant = MistSurfaceVariant,
    onSurfaceVariant = SlateSubtle,
    outline = SlateOutline,
    outlineVariant = Color(0xFFDCE4EF),
)

@Immutable
data class VisualStyleConfig(
    val isDark: Boolean = true,
    val isLiquidGlass: Boolean = true
)

val LocalVisualStyle = staticCompositionLocalOf { VisualStyleConfig() }

@Composable
fun AutoLogTheme(
    darkTheme: Boolean,
    liquidGlass: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(
        LocalVisualStyle provides VisualStyleConfig(isDark = darkTheme, isLiquidGlass = liquidGlass)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

/**
 * Root atmospheric backdrop: when Liquid Glass mode is ON, renders soft luminous radial aurora orbs
 * behind translucent glass surfaces so the frosted refractive aesthetic genuinely shines.
 * When OFF, renders a clean, high-contrast solid Material 3 background.
 */
@Composable
fun AutoLogBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalVisualStyle.current
    val baseBg = MaterialTheme.colorScheme.background

    val backdropModifier = if (style.isLiquidGlass) {
        modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                if (style.isDark) {
                    // Luminous deep twilight aurora mesh for dark Liquid Glass
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0EA5E9).copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.08f),
                            radius = size.width * 0.92f
                        ),
                        radius = size.width * 0.92f,
                        center = Offset(size.width * 0.12f, size.height * 0.08f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF8B5CF6).copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.36f),
                            radius = size.width * 0.85f
                        ),
                        radius = size.width * 0.85f,
                        center = Offset(size.width * 0.92f, size.height * 0.36f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFF59E0B).copy(alpha = 0.13f), Color.Transparent),
                            center = Offset(size.width * 0.25f, size.height * 0.86f),
                            radius = size.width * 0.80f
                        ),
                        radius = size.width * 0.80f,
                        center = Offset(size.width * 0.25f, size.height * 0.86f)
                    )
                } else {
                    // Crisp prismatic sky & ice-glass washes for light Liquid Glass
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(size.width * 0.10f, size.height * 0.06f),
                            radius = size.width * 0.90f
                        ),
                        radius = size.width * 0.90f,
                        center = Offset(size.width * 0.10f, size.height * 0.06f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFA78BFA).copy(alpha = 0.17f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.30f),
                            radius = size.width * 0.80f
                        ),
                        radius = size.width * 0.80f,
                        center = Offset(size.width * 0.92f, size.height * 0.30f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFCD34D).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.20f, size.height * 0.85f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.20f, size.height * 0.85f)
                    )
                }
            }
    } else {
        modifier
            .fillMaxSize()
            .background(baseBg)
    }

    Box(modifier = backdropModifier, content = content)
}

/**
 * Adaptive card that renders either as a refractive Liquid Glass panel (with specular top-left rim
 * highlight, translucent sheen gradient, and inner glow) or a crisp solid Material 3 card depending
 * on the user's Liquid Glass setting.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    accentTint: Color? = null,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalVisualStyle.current
    val cs = MaterialTheme.colorScheme

    if (style.isLiquidGlass) {
        val fillBrush = if (style.isDark) {
            val topTint = accentTint?.copy(alpha = 0.18f) ?: Color(0xFFFFFFFF).copy(alpha = 0.11f)
            val botTint = accentTint?.copy(alpha = 0.06f) ?: Color(0xFF94A3B8).copy(alpha = 0.04f)
            Brush.linearGradient(
                colors = listOf(topTint, Color(0xFF172136).copy(alpha = 0.56f), botTint),
                start = Offset(0f, 0f),
                end = Offset(700f, 700f)
            )
        } else {
            val topTint = accentTint?.copy(alpha = 0.14f) ?: Color.White.copy(alpha = 0.78f)
            val botTint = accentTint?.copy(alpha = 0.05f) ?: Color(0xFFE0F2FE).copy(alpha = 0.44f)
            Brush.linearGradient(
                colors = listOf(topTint, Color.White.copy(alpha = 0.58f), botTint),
                start = Offset(0f, 0f),
                end = Offset(700f, 700f)
            )
        }

        val borderBrush = if (style.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    (accentTint ?: ElectricCyan).copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.07f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    (accentTint ?: CobaltPrimary).copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.45f)
                )
            )
        }

        val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

        Box(
            modifier = modifier
                .clip(shape)
                .background(fillBrush)
                .border(width = 1.dp, brush = borderBrush, shape = shape)
                .then(clickMod)
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    } else {
        val bg = if (accentTint != null) {
            if (style.isDark) cs.surface else cs.surface
        } else {
            cs.surface
        }
        val borderColor = if (accentTint != null) {
            accentTint.copy(alpha = if (style.isDark) 0.45f else 0.35f)
        } else {
            cs.outlineVariant
        }
        Surface(
            modifier = modifier,
            shape = shape,
            color = bg,
            tonalElevation = if (style.isDark) 2.dp else 1.dp,
            shadowElevation = if (style.isDark) 0.dp else 2.dp,
            border = BorderStroke(1.dp, borderColor),
            onClick = onClick ?: {},
            enabled = onClick != null
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}
