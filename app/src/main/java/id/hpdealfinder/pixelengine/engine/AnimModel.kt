package id.hpdealfinder.pixelengine.engine

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset

/** Lima kategori animasi wajib per karakter. */
enum class AnimType { IDLE, MOVEMENT, ATTACK, SPECIAL, ULTIMATE }

/**
 * Satu cell di dalam atlas.
 * holdTicks menahan frame tertentu beberapa tick untuk timing serempak per scene.
 */
@Immutable
data class SpriteFrame(
    val col: Int,
    val row: Int,
    val holdTicks: Int = 1,
) {
    init {
        require(col >= 0 && row >= 0) { "Index cell tidak boleh negatif." }
        require(holdTicks >= 1) { "holdTicks minimal 1." }
    }
}

/**
 * Pola gerak lokal untuk Movement. Karakter tidak pernah meninggalkan anchor aslinya lebih dari travelPx.
 */
enum class TravelMode {
    NONE,
    FORWARD_BACK,
    HOP,
    SIDESTEP,
}

@Immutable
data class SpriteAnimation(
    val type: AnimType,
    val atlasKey: String,
    val frameWidth: Int,
    val frameHeight: Int,
    val frames: List<SpriteFrame>,
    val tickMs: Int,
    val loop: Boolean,
    val pivot: Offset,
    val nextOnFinish: AnimType? = AnimType.IDLE,
    val travelMode: TravelMode = TravelMode.NONE,
    val travelPx: Int = 0,
    val flipX: Boolean = false,
) {
    init {
        require(frames.isNotEmpty()) { "Animasi $type tidak punya frame." }
        require(tickMs > 0) { "tickMs harus positif." }
        require(frameWidth > 0 && frameHeight > 0) { "Ukuran frame harus positif." }
        if (!loop) {
            require(nextOnFinish != null) {
                "Animasi one-shot $type wajib punya nextOnFinish."
            }
        }
    }

    val cycleMs: Int get() = frames.sumOf { it.holdTicks } * tickMs
}

@Immutable
data class CharacterDef(
    val id: Int,
    val name: String,
    val anchor: IntOffset,
    val animations: Map<AnimType, SpriteAnimation>,
    val sizeMultiplier: Int = 1,
    val zOrder: Int = 0,
) {
    init {
        require(animations.keys.containsAll(AnimType.entries.toSet())) {
            "Karakter $name kurang animasi: " +
                (AnimType.entries.toSet() - animations.keys).joinToString()
        }
        require(sizeMultiplier >= 1) { "sizeMultiplier minimal 1." }
    }

    val idle: SpriteAnimation get() = animations.getValue(AnimType.IDLE)
}

@Immutable
data class SceneSize(val width: Int, val height: Int)
