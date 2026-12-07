package id.hpdealfinder.pixelengine.engine

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/**
 * Satu clock terpusat untuk seluruh scene 13 karakter, berhenti saat app di background.
 */
@Composable
fun SceneClock(
    states: List<CharacterAnimState>,
    running: Boolean = true,
    onTick: (dtMs: Float) -> Unit = {},
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(states, running, lifecycleOwner) {
        if (!running) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var prev = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dtMs = ((now - prev) / 1_000_000f).coerceIn(0f, 64f)
                prev = now
                for (i in states.indices) {
                    states[i].advance(dtMs)
                }
                onTick(dtMs)
            }
        }
    }
}
