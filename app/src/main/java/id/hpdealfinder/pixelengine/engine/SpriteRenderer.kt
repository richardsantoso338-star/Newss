package id.hpdealfinder.pixelengine.engine

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Renderer scene pixel-perfect: satu Canvas menggambar seluruh 13 karakter
 * dengan FilterQuality.None, scale integer, dan IntOffset.
 */
@Composable
fun SpriteScene(
    states: List<CharacterAnimState>,
    atlases: Map<String, ImageBitmap>,
    sceneSize: SceneSize,
    modifier: Modifier = Modifier,
    showAnchors: Boolean = false,
) {
    val ordered = rememberOrdered(states)

    Canvas(modifier) {
        val scale = integerScaleFor(size.width, size.height, sceneSize)

        val sceneW = sceneSize.width * scale
        val sceneH = sceneSize.height * scale
        val originX = ((size.width - sceneW) / 2f).roundToInt()
        val originY = ((size.height - sceneH) / 2f).roundToInt()

        // Bayangan lantai piksel tajam di bawah tiap figur (terutama figur ground & proyeksi udara)
        for (state in ordered) {
            drawGroundShadow(
                state = state,
                scale = scale,
                originX = originX,
                originY = originY,
            )
        }

        for (state in ordered) {
            drawCharacter(
                state = state,
                atlases = atlases,
                scale = scale,
                originX = originX,
                originY = originY,
                showAnchors = showAnchors,
            )
        }
    }
}

private fun DrawScope.drawGroundShadow(
    state: CharacterAnimState,
    scale: Int,
    originX: Int,
    originY: Int,
) {
    val def = state.def
    val isFloating = state.current.pivot.y < 0.7f
    val floorY = if (isFloating) 138 else def.anchor.y
    val lift = (floorY - (def.anchor.y + state.travel.y)).coerceAtLeast(0)
    val shadowW = ((if (def.id == 10) 26 else 18) - lift / 12).coerceAtLeast(10) * scale
    val shadowH = (if (isFloating) 2 else 3) * scale
    val alpha = if (isFloating) 0.22f else 0.42f
    val cx = originX + (def.anchor.x + state.travel.x) * scale
    val cy = originY + floorY * scale
    drawRect(
        color = Color.Black.copy(alpha = alpha),
        topLeft = Offset((cx - shadowW / 2).toFloat(), cy.toFloat()),
        size = Size(shadowW.toFloat(), shadowH.toFloat()),
    )
}

private fun DrawScope.drawCharacter(
    state: CharacterAnimState,
    atlases: Map<String, ImageBitmap>,
    scale: Int,
    originX: Int,
    originY: Int,
    showAnchors: Boolean,
) {
    val def = state.def
    val anim = state.current
    val atlas = atlases[anim.atlasKey] ?: return
    val frame = anim.frames.getOrNull(state.frameIndex) ?: return

    val unit = scale * def.sizeMultiplier
    val dstW = anim.frameWidth * unit
    val dstH = anim.frameHeight * unit

    val anchorX = originX + def.anchor.x * scale + state.travel.x * scale
    val anchorY = originY + def.anchor.y * scale + state.travel.y * scale

    val x = anchorX - (anim.pivot.x * dstW).roundToInt()
    val y = anchorY - (anim.pivot.y * dstH).roundToInt()

    val src = IntOffset(frame.col * anim.frameWidth, frame.row * anim.frameHeight)
    val srcSize = IntSize(anim.frameWidth, anim.frameHeight)

    if (anim.flipX) {
        scale(
            scaleX = -1f,
            scaleY = 1f,
            pivot = Offset(x = x + dstW / 2f, y = y + dstH / 2f),
        ) {
            drawImage(
                image = atlas,
                srcOffset = src,
                srcSize = srcSize,
                dstOffset = IntOffset(x, y),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.None,
            )
        }
    } else {
        drawImage(
            image = atlas,
            srcOffset = src,
            srcSize = srcSize,
            dstOffset = IntOffset(x, y),
            dstSize = IntSize(dstW, dstH),
            filterQuality = FilterQuality.None,
        )
    }

    if (showAnchors) {
        drawRect(
            color = Color(0xFF00E5FF),
            topLeft = Offset(
                anchorX.toFloat() - scale,
                anchorY.toFloat() - scale,
            ),
            size = Size(
                (scale * 2).toFloat(),
                (scale * 2).toFloat(),
            ),
        )
    }
}

/** Scale integer terdekat ke bawah agar piksel tetap seragam tanpa pecahan. */
fun integerScaleFor(canvasW: Float, canvasH: Float, scene: SceneSize): Int {
    if (scene.width <= 0 || scene.height <= 0) return 1
    val byWidth = (canvasW / scene.width).toInt()
    val byHeight = (canvasH / scene.height).toInt()
    return minOf(byWidth, byHeight).coerceAtLeast(1)
}

@Composable
private fun rememberOrdered(states: List<CharacterAnimState>): List<CharacterAnimState> =
    remember(states) {
        states.sortedBy { it.def.zOrder }
    }
