package id.hpdealfinder.ui.glasmio

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.min

/**
 * Shared live-backdrop state for Glasmio liquid glass surfaces.
 * Separates sampledContent (the scrolling feed) from overlayContent (floating glass bars & pills)
 * so glass panels sample real blurred & refracted pixels underneath without draw recursion.
 */
@Stable
class GlasmioBackdropState(
    val layer: GraphicsLayer
) {
    var rootOrigin by mutableStateOf(Offset.Zero)
    var sourceRevision by mutableLongStateOf(0L)
}

val LocalGlasmioBackdrop = staticCompositionLocalOf<GlasmioBackdropState?> { null }

@Composable
fun GlasmioBackdropHost(
    modifier: Modifier = Modifier,
    sampledContent: @Composable BoxScope.() -> Unit,
    overlayContent: @Composable BoxScope.() -> Unit
) {
    val sharedLayer = rememberGraphicsLayer()
    val backdropState = remember(sharedLayer) { GlasmioBackdropState(sharedLayer) }

    CompositionLocalProvider(LocalGlasmioBackdrop provides backdropState) {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        backdropState.rootOrigin = coords.positionInRoot()
                    }
                    .drawWithContent {
                        sharedLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(sharedLayer)
                        backdropState.sourceRevision++
                    },
                content = sampledContent
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                content = overlayContent
            )
        }
    }
}

/**
 * AGSL Liquid Glass lens refraction + subtle edge chromatic dispersion shader (API 33+).
 * Ported in spirit from Glasmio's NativeGlassRefraction & GlassSdf formulas.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float refractionStrength;
uniform float edgeThickness;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(resolution * 0.5, float2(1.0));
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float2 centered = fragCoord - halfSize;
    float sdf = sdRoundedBox(centered, halfSize, r);

    if (sdf > 1.0) {
        return content.eval(fragCoord);
    }

    float innerDist = max(-sdf, 0.0);
    float edgeBand = 1.0 - smoothstep(0.0, max(edgeThickness, 1.0), innerDist);

    // Outward radial normal approximation for optical lens bend near glass bevel
    float2 normDir = length(centered) > 0.001 ? normalize(centered) : float2(0.0, -1.0);
    float2 refractOffset = normDir * (edgeBand * edgeBand * refractionStrength);

    // Subtle spectral dispersion along glass bevel
    float chroma = edgeBand * refractionStrength * 0.22;
    half4 cR = content.eval(clamp(fragCoord - refractOffset - normDir * chroma, float2(0.0), resolution));
    half4 cG = content.eval(clamp(fragCoord - refractOffset, float2(0.0), resolution));
    half4 cB = content.eval(clamp(fragCoord - refractOffset + normDir * chroma, float2(0.0), resolution));

    half4 refracted = half4(cR.r, cG.g, cB.b, cG.a);

    // Subtle specular rim boost on upper edge
    float topRim = clamp(-normDir.y * 0.5 + 0.5, 0.0, 1.0) * edgeBand;
    refracted.rgb += half3(topRim * 0.08);
    return refracted;
}
"""

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurRenderEffect(radiusPx: Float): AndroidRenderEffect? {
    if (radiusPx <= 0.5f) return null
    return runCatching {
        AndroidRenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
    }.getOrNull()
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassRenderEffect(
    blurRadiusPx: Float,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    refractionStrengthPx: Float,
    edgeThicknessPx: Float
): AndroidRenderEffect? {
    return runCatching {
        val blur = AndroidRenderEffect.createBlurEffect(
            blurRadiusPx.coerceAtLeast(1f),
            blurRadiusPx.coerceAtLeast(1f),
            Shader.TileMode.CLAMP
        )
        val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
            setFloatUniform("resolution", widthPx.coerceAtLeast(2f), heightPx.coerceAtLeast(2f))
            setFloatUniform("cornerRadius", cornerRadiusPx.coerceAtLeast(1f))
            setFloatUniform("refractionStrength", refractionStrengthPx)
            setFloatUniform("edgeThickness", edgeThicknessPx.coerceAtLeast(2f))
        }
        val lensEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        AndroidRenderEffect.createChainEffect(lensEffect, blur)
    }.getOrNull()
}

/**
 * Applies Glasmio Liquid Glass material to any composable surface:
 * - Samples live pixels from [LocalGlasmioBackdrop]
 * - Applies hardware RenderEffect blur (API 31+) & AGSL edge refraction (API 33+)
 * - Renders Clear-to-Tinted diffusion coating, specular rim strokes, and subtle depth shadow
 * - Falls back cleanly when Reduce Transparency is enabled or on older Android versions
 */
fun Modifier.glasmioGlassSurface(
    shape: Shape,
    cornerRadiusHint: Dp = 24.dp,
    prominent: Boolean = false,
    tintColor: Color? = null,
    blurRadius: Dp = 20.dp,
    refractionStrength: Dp = 8.dp,
    elevationShadow: Boolean = true,
    backdropOverride: GlasmioBackdropState? = null
): Modifier = composed {
    val appearance = GlasmioTheme.appearance
    val colors = GlasmioTheme.colors
    val backdrop = backdropOverride ?: LocalGlasmioBackdrop.current
    val density = LocalDensity.current
    val glassLayer = rememberGraphicsLayer()

    var surfaceOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var surfaceSize by remember { mutableStateOf(Size.Zero) }

    val diffusion = appearance.resolvedGlassDiffusion
    val blurPx = with(density) { lerp(8.dp.toPx(), blurRadius.toPx(), 0.35f + diffusion * 0.65f) }
    val refractPx = with(density) { refractionStrength.toPx() }
    val edgePx = with(density) { 18.dp.toPx() }
    val cornerPx = with(density) { cornerRadiusHint.toPx() }

    val baseTint = when {
        tintColor != null -> tintColor
        prominent -> colors.prominentContainer
        else -> colors.elevatedBackground
    }

    val effectiveAlpha = when {
        appearance.reduceTransparency -> if (prominent) 0.96f else 0.98f
        prominent -> lerp(0.72f, 0.92f, diffusion)
        colors.isDark -> lerp(0.36f, 0.78f, diffusion)
        else -> lerp(0.46f, 0.86f, diffusion)
    }

    this
        .onGloballyPositioned { coords ->
            surfaceOriginInRoot = coords.positionInRoot()
            surfaceSize = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
        }
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            val clip = Path().apply { addOutline(outline) }

            if (elevationShadow) {
                val shadowColor = if (colors.isDark) {
                    Color.Black.copy(alpha = 0.42f)
                } else {
                    Color.Black.copy(alpha = 0.11f)
                }
                val shadowOffsetY = 5.dp.toPx()
                translate(top = shadowOffsetY) {
                    drawOutline(
                        outline = outline,
                        color = shadowColor
                    )
                }
            }

            clipPath(clip) {
                if (backdrop != null && appearance.usesBackdrop && surfaceSize.width > 1f && surfaceSize.height > 1f) {
                    val relOffset = surfaceOriginInRoot - backdrop.rootOrigin
                    // Trigger redraw when backdrop changes
                    @Suppress("UNUSED_VARIABLE")
                    val rev = backdrop.sourceRevision

                    val effect = when {
                        appearance.usesRefraction && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                            createLiquidGlassRenderEffect(
                                blurRadiusPx = blurPx,
                                widthPx = size.width,
                                heightPx = size.height,
                                cornerRadiusPx = min(cornerPx, min(size.width, size.height) * 0.5f),
                                refractionStrengthPx = refractPx,
                                edgeThicknessPx = edgePx
                            )
                        }
                        appearance.usesBackdropBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                            createBlurRenderEffect(blurPx)
                        }
                        else -> null
                    }

                    if (effect != null) {
                        glassLayer.renderEffect = effect.asComposeRenderEffect()
                        glassLayer.record {
                            translate(left = -relOffset.x, top = -relOffset.y) {
                                drawLayer(backdrop.layer)
                            }
                        }
                        drawLayer(glassLayer)
                    } else {
                        // Crisp fallback on API < 31: draw dimmed backdrop layer cleanly
                        translate(left = -relOffset.x, top = -relOffset.y) {
                            drawLayer(backdrop.layer)
                        }
                    }
                }

                // Diffusion coating
                drawRect(color = baseTint.copy(alpha = effectiveAlpha))

                // Subtle internal vertical luminance gradient (Glasmio specular face)
                val faceBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.28f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (colors.isDark) 0.16f else 0.04f)
                    )
                )
                drawRect(brush = faceBrush)
            }

            // Outer hairline / specular rim highlight
            val rimBrush = Brush.verticalGradient(
                colors = listOf(
                    colors.specularTop,
                    colors.subtleStroke.copy(alpha = 0.35f),
                    colors.specularBottom
                )
            )
            drawOutline(
                outline = outline,
                brush = rimBrush,
                style = Stroke(width = 1.dp.toPx())
            )
        }
}

/**
 * Finger-driven spring press physics + subtle directional highlight inspired by Glasmio's
 * InteractiveHighlight modifier.
 */
fun Modifier.glasmioInteractiveScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    var touchOffset by remember { mutableStateOf(Offset.Unspecified) }

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glasmioInteractiveScale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.18f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glasmioInteractiveGlow"
    )

    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                touchOffset = down.position
                waitForUpOrCancellation()
                isPressed = false
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (glowAlpha > 0.005f && touchOffset != Offset.Unspecified) {
                val radius = size.maxDimension * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = glowAlpha),
                            Color.Transparent
                        ),
                        center = touchOffset,
                        radius = radius.coerceAtLeast(12f)
                    ),
                    radius = radius.coerceAtLeast(12f),
                    center = touchOffset
                )
            }
        }
}
