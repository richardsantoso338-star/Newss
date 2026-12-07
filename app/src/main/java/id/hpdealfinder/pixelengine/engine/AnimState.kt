package id.hpdealfinder.pixelengine.engine

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * State machine animasi untuk SATU karakter.
 */
@Stable
class CharacterAnimState(val def: CharacterDef) {

    var current by mutableStateOf(def.idle)
        private set

    var frameIndex by mutableIntStateOf(0)
        private set

    var travel by mutableStateOf(IntOffset.Zero)
        private set

    var completedCycles by mutableIntStateOf(0)
        private set

    private var accMs = 0f
    private var holdLeft = def.idle.frames.first().holdTicks
    private var elapsedTicks = 0
    private var totalTicks = def.idle.frames.sumOf { it.holdTicks }

    fun play(type: AnimType, force: Boolean = false) {
        val next = def.animations[type] ?: return
        if (!force && next.type == current.type) return
        current = next
        frameIndex = 0
        accMs = 0f
        holdLeft = next.frames.first().holdTicks
        elapsedTicks = 0
        totalTicks = next.frames.sumOf { it.holdTicks }
        travel = IntOffset.Zero
    }

    fun resetToIdle() = play(AnimType.IDLE, force = true)

    fun advance(dtMs: Float) {
        val anim = current
        accMs += dtMs

        var guard = 0
        while (accMs >= anim.tickMs) {
            accMs -= anim.tickMs
            elapsedTicks++

            if (++guard > 240) {
                accMs = 0f
                break
            }

            holdLeft--
            if (holdLeft > 0) continue

            val isLastFrame = frameIndex == anim.frames.lastIndex
            if (isLastFrame && !anim.loop) {
                completedCycles++
                val next = anim.nextOnFinish
                if (next != null && next != anim.type) {
                    play(next, force = true)
                    return
                }
                holdLeft = anim.frames.last().holdTicks
                return
            }

            frameIndex = if (isLastFrame) {
                if (anim.loop) completedCycles++
                elapsedTicks = 0
                0
            } else {
                frameIndex + 1
            }
            holdLeft = anim.frames[frameIndex].holdTicks
        }

        travel = computeTravel(anim)
    }

    private fun computeTravel(anim: SpriteAnimation): IntOffset {
        if (anim.travelMode == TravelMode.NONE || anim.travelPx == 0) {
            return IntOffset.Zero
        }
        val progress = if (totalTicks <= 0) 0f else {
            (elapsedTicks.toFloat() / totalTicks).coerceIn(0f, 1f)
        }
        val eased = sin(progress * PI).toFloat()
        val d = (eased * anim.travelPx).roundToInt()
        return when (anim.travelMode) {
            TravelMode.FORWARD_BACK -> IntOffset(d, 0)
            TravelMode.SIDESTEP -> IntOffset(-d, 0)
            TravelMode.HOP -> IntOffset(0, -d)
            TravelMode.NONE -> IntOffset.Zero
        }
    }

    fun debugLine(): String =
        "${def.name}: ${current.type} f=$frameIndex/${current.frames.lastIndex} " +
            "travel=(${travel.x},${travel.y}) cycles=$completedCycles"
}
