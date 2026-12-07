package id.hpdealfinder.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.hpdealfinder.pixelengine.data.CharacterCatalog
import id.hpdealfinder.pixelengine.engine.AnimType
import id.hpdealfinder.pixelengine.engine.AtlasBundle
import id.hpdealfinder.pixelengine.engine.AtlasLoader
import id.hpdealfinder.pixelengine.engine.CharacterAnimState
import id.hpdealfinder.pixelengine.engine.SceneClock
import id.hpdealfinder.pixelengine.engine.SpriteScene
import kotlin.random.Random

/**
 * Overlay stage animasi pixel-art 13 karakter asli (assets/atlas/char_01..char_13.png)
 * menggunakan PixelEngine (AtlasLoader + SceneClock + SpriteScene nearest-neighbor).
 *
 * - Ditempatkan di bawah-tengah di atas bottom navigation (ukuran 160-180dp).
 * - Touch pass-through ke UI di belakangnya; hanya badge debug pojok kiri yang bisa diklik.
 * - Satu karakter dipilih acak sekali saat dimuat untuk memicu animasi Ultimate.
 */
@Composable
fun AssemblePixelStageOverlay(
    showUltimateDebug: Boolean,
    onDismissUltimateDebug: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val characters = remember { CharacterCatalog.characters }
    val states = remember(characters) { characters.map { CharacterAnimState(it) } }
    val ultimateIndex = remember(characters.size) { Random.nextInt(characters.size) }
    val ultHeroName = remember(ultimateIndex) { characters[ultimateIndex].name }

    var bundle by remember { mutableStateOf<AtlasBundle?>(null) }
    var problems by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        val loaded = AtlasLoader.loadAll(context, CharacterCatalog.atlasKeys)
        bundle = loaded
        problems = AtlasLoader.validate(loaded.atlases, characters) +
            loaded.missing.map { "Atlas hilang: assets/atlas/$it.png" }
    }

    // Penjadwal otonom: setiap karakter memicu variasi MOVEMENT/ATTACK/SPECIAL,
    // sementara hero terpilih memicu ULTIMATE di awal & berkala.
    var elapsedMs by remember { mutableFloatStateOf(0f) }
    val nextActionAtMs = remember(states.size) {
        FloatArray(states.size) { idx -> 750f + (idx * 380f) }
    }
    val actionCounters = remember(states.size) { IntArray(states.size) { it } }
    var nextUltAtMs by remember { mutableFloatStateOf(950f) }

    SceneClock(
        states = states,
        running = bundle?.isUsable == true,
    ) { dtMs ->
        elapsedMs += dtMs

        if (elapsedMs >= nextUltAtMs) {
            states.getOrNull(ultimateIndex)?.play(AnimType.ULTIMATE, force = true)
            nextUltAtMs = elapsedMs + 7600f
        }

        for (i in states.indices) {
            val state = states[i]
            if (state.current.type == AnimType.ULTIMATE) continue
            if (elapsedMs >= nextActionAtMs[i]) {
                if (state.current.type == AnimType.IDLE) {
                    val step = ++actionCounters[i]
                    val pick = when ((uHash(i * 41 + 7, step)) % 5) {
                        0, 1 -> AnimType.MOVEMENT
                        2, 3 -> AnimType.ATTACK
                        else -> AnimType.SPECIAL
                    }
                    state.play(pick, force = true)
                }
                val cooldown = 1550f + (uHash(i * 19, actionCounters[i]) % 1650)
                nextActionAtMs[i] = elapsedMs + cooldown
            }
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.18f to Color(0x66090C12),
                    0.55f to Color(0x9E090C12),
                    1f to Color(0xBA090C12),
                ),
            )
            .testTag("assemble_pixel_stage_overlay"),
    ) {
        // Vignette radial tipis agar sprite tetap kontras di atas feed terang/gelap
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        0f to Color(0x380B0F17),
                        0.72f to Color(0x660B0F17),
                        1f to Color(0xA6080A0F),
                    ),
                ),
        )

        val current = bundle
        if (current != null && current.isUsable) {
            SpriteScene(
                states = states,
                atlases = current.atlases,
                sceneSize = CharacterCatalog.SCENE,
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .testTag("assemble_pixel_stage_canvas"),
                showAnchors = false,
            )
        }

        if (problems.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color(0xCC2A0E12), RoundedCornerShape(6.dp))
                    .padding(6.dp),
            ) {
                Text(
                    text = "${problems.size} masalah aset:",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                problems.take(3).forEach { err ->
                    Text(
                        text = "• $err",
                        color = Color(0xFFFFB4B4),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }

        if (showUltimateDebug) {
            Text(
                text = "Ultimate: $ultHeroName",
                color = Color(0xFFF3F6FC),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 6.dp)
                    .background(Color(0x990A0D14), RoundedCornerShape(4.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissUltimateDebug,
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("assemble_ult_debug_label"),
            )
        }
    }
}

private fun uHash(a: Int, b: Int): Int {
    var h = a * 0x27D4EB2D xor (b + 0x9E3779B9.toInt())
    h = h xor (h ushr 15); h *= 0x2C1B3C6D
    h = h xor (h ushr 12); h *= 0x297A2D39
    h = h xor (h ushr 15)
    return h and 0x7FFFFFFF
}
