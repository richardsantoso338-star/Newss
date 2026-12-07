package id.hpdealfinder.ui.glasmio

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
fun supportsLiquidGlassShaders(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsGlassBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

const val DefaultGlassDiffusion: Float = 0.5f

fun normalizeGlassDiffusion(value: Float): Float =
    value.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: DefaultGlassDiffusion

@Immutable
data class GlassAppearance(
    val liquidGlassEnabled: Boolean = true,
    val reduceTransparency: Boolean = false,
    val adaptiveColorScheme: Boolean = true,
    val glassDiffusion: Float = DefaultGlassDiffusion
) {
    val usesRefraction: Boolean
        get() = liquidGlassEnabled && !reduceTransparency && supportsLiquidGlassShaders()

    val usesBackdropBlur: Boolean
        get() = !reduceTransparency && supportsGlassBlur()

    val usesBackdrop: Boolean
        get() = !reduceTransparency

    val resolvedGlassDiffusion: Float
        get() = normalizeGlassDiffusion(glassDiffusion)
}

@Immutable
data class GlassColors(
    val isDark: Boolean,
    val accent: Color,
    val content: Color,
    val secondaryContent: Color,
    val container: Color,
    val prominentContainer: Color,
    val subtleStroke: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val groupedBackground: Color,
    val elevatedBackground: Color,
    val separator: Color,
    val segmentedTrack: Color,
    val switchOnGreen: Color,
    val destructive: Color
)

@Immutable
data class GlassDimensions(
    val compactCornerRadius: Dp = 16.dp,
    val regularCornerRadius: Dp = 26.dp,
    val sheetCornerRadius: Dp = 32.dp,
    val controlHeight: Dp = 46.dp,
    val bottomBarHeight: Dp = 64.dp
)

fun defaultGlassColors(
    isDark: Boolean,
    accent: Color = if (isDark) Color(0xFF2997FF) else Color(0xFF0066CC)
): GlassColors {
    return GlassColors(
        isDark = isDark,
        accent = accent,
        content = if (isDark) Color(0xFFF3F5F7) else Color(0xFF000000),
        secondaryContent = if (isDark) Color(0xB2EBEBF5) else Color(0x99000000),
        container = if (isDark) {
            Color(0xFF1C1C1E).copy(alpha = 0.62f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.72f)
        },
        prominentContainer = accent.copy(alpha = if (isDark) 0.80f else 0.88f),
        subtleStroke = if (isDark) Color(0x33FFFFFF) else Color(0x99FFFFFF),
        specularTop = if (isDark) Color(0x52FFFFFF) else Color(0xCCFFFFFF),
        specularBottom = if (isDark) Color(0x14FFFFFF) else Color(0x38000000),
        groupedBackground = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7),
        elevatedBackground = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF),
        separator = if (isDark) Color(0x2BFFFFFF) else Color(0xFFD9D9D9),
        segmentedTrack = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0x1A767680),
        switchOnGreen = if (isDark) Color(0xFF30D158) else Color(0xFF34C759),
        destructive = if (isDark) Color(0xFFFF4245) else Color(0xFFFF383C)
    )
}

val LocalGlassAppearance = staticCompositionLocalOf { GlassAppearance() }
val LocalGlassColors = compositionLocalOf { defaultGlassColors(isDark = false) }
val LocalGlassDimensions = staticCompositionLocalOf { GlassDimensions() }

@Composable
fun ProvideGlasmioTheme(
    isDark: Boolean,
    accent: Color,
    appearance: GlassAppearance = GlassAppearance(),
    dimensions: GlassDimensions = GlassDimensions(),
    content: @Composable () -> Unit
) {
    val colors = defaultGlassColors(isDark = isDark, accent = accent)
    CompositionLocalProvider(
        LocalGlassAppearance provides appearance,
        LocalGlassColors provides colors,
        LocalGlassDimensions provides dimensions,
        content = content
    )
}

object GlasmioTheme {
    val colors: GlassColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassColors.current

    val appearance: GlassAppearance
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassAppearance.current

    val dimensions: GlassDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassDimensions.current
}
