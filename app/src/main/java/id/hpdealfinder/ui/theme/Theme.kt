package id.hpdealfinder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.hpdealfinder.ui.glasmio.GlassAppearance
import id.hpdealfinder.ui.glasmio.ProvideGlasmioTheme

enum class AppThemeMode(val label: String) {
    SYSTEM("Otomatis"),
    LIGHT("Terang"),
    DARK("Gelap");

    companion object {
        fun fromName(name: String?): AppThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

@Immutable
data class MallHuntSemanticColors(
    val freeBg: Color,
    val freeText: Color,
    val reviewBg: Color,
    val reviewText: Color,
    val warningBg: Color,
    val warningText: Color,
    val warmBg: Color,
    val warmText: Color,
    val soldOutBg: Color,
    val soldOutText: Color,
    val trendingBg: Color,
    val trendingText: Color,
    val cardBorder: Color,
    val hairline: Color,
    val spineLine: Color,
    val verifiedBlue: Color,
    val actionBlue: Color,
    val likeRed: Color,
    val groupedBg: Color,
    val elevatedCardBg: Color
)

private val LightSemanticColors = MallHuntSemanticColors(
    freeBg = EmeraldSoftBg,
    freeText = EmeraldSoftText,
    reviewBg = SkyReviewBg,
    reviewText = SkyReviewText,
    warningBg = AmberQuotaBg,
    warningText = AmberQuotaText,
    warmBg = WarmOrangeBg,
    warmText = WarmOrangeText,
    soldOutBg = CoralErrorBg,
    soldOutText = CoralErrorText,
    trendingBg = ThreadsTrendingYellow,
    trendingText = ThreadsTrendingInk,
    cardBorder = ThreadsLightOutline,
    hairline = ThreadsLightOutline,
    spineLine = Color(0xFFDADADA),
    verifiedBlue = ThreadsVerifiedBlue,
    actionBlue = AppleActionBlue,
    likeRed = ThreadsLikeRed,
    groupedBg = IosGroupedBgLight,
    elevatedCardBg = ThreadsLightSurface
)

private val DarkSemanticColors = MallHuntSemanticColors(
    freeBg = MintDarkSoftBg,
    freeText = MintDarkSoftText,
    reviewBg = SkyDarkBg,
    reviewText = SkyDarkText,
    warningBg = AmberDarkBg,
    warningText = AmberDarkText,
    warmBg = WarmOrangeDarkBg,
    warmText = WarmOrangeDarkText,
    soldOutBg = CoralDarkBg,
    soldOutText = CoralDarkText,
    trendingBg = ThreadsTrendingYellow,
    trendingText = ThreadsTrendingInk,
    cardBorder = ThreadsDarkOutline,
    hairline = ThreadsDarkOutline,
    spineLine = Color(0xFF333333),
    verifiedBlue = ThreadsVerifiedBlue,
    actionBlue = AppleActionBlueDark,
    likeRed = ThreadsLikeRed,
    groupedBg = IosGroupedBgDark,
    elevatedCardBg = IosElevatedCardDark
)

val LocalMallHuntColors = staticCompositionLocalOf { LightSemanticColors }

private val MallHuntShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val LightColorScheme = lightColorScheme(
    primary = ThreadsLightInk,
    onPrimary = ThreadsLightBg,
    primaryContainer = ThreadsLightElevated,
    onPrimaryContainer = ThreadsLightInk,
    secondary = AppleActionBlue,
    secondaryContainer = SkyReviewBg,
    onSecondaryContainer = SkyReviewText,
    tertiary = AmberQuotaText,
    tertiaryContainer = AmberQuotaBg,
    background = ThreadsLightBg,
    onBackground = ThreadsLightInk,
    surface = ThreadsLightSurface,
    onSurface = ThreadsLightInk,
    surfaceVariant = ThreadsLightElevated,
    onSurfaceVariant = ThreadsLightMuted,
    outline = ThreadsLightOutline,
    error = CoralErrorText,
    errorContainer = CoralErrorBg,
    onErrorContainer = CoralErrorText
)

private val DarkColorScheme = darkColorScheme(
    primary = ThreadsDarkInk,
    onPrimary = ThreadsDarkBg,
    primaryContainer = ThreadsDarkElevated,
    onPrimaryContainer = ThreadsDarkInk,
    secondary = AppleActionBlueDark,
    secondaryContainer = SkyDarkBg,
    onSecondaryContainer = SkyDarkText,
    tertiary = AmberDarkText,
    tertiaryContainer = AmberDarkBg,
    background = ThreadsDarkBg,
    onBackground = ThreadsDarkInk,
    surface = ThreadsDarkSurface,
    onSurface = ThreadsDarkInk,
    surfaceVariant = ThreadsDarkElevated,
    onSurfaceVariant = ThreadsDarkMuted,
    outline = ThreadsDarkOutline,
    error = CoralDarkText,
    errorContainer = CoralDarkBg,
    onErrorContainer = CoralDarkText
)

@Composable
fun MallHuntTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    glassAppearance: GlassAppearance = GlassAppearance(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalMallHuntColors provides semanticColors) {
        ProvideGlasmioTheme(
            isDark = darkTheme,
            accent = if (darkTheme) AppleActionBlueDark else AppleActionBlue,
            appearance = glassAppearance
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = MallHuntTypography,
                shapes = MallHuntShapes,
                content = content
            )
        }
    }
}
