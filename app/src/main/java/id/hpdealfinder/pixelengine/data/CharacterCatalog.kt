package id.hpdealfinder.pixelengine.data

import androidx.compose.ui.unit.IntOffset
import id.hpdealfinder.pixelengine.engine.AnimType
import id.hpdealfinder.pixelengine.engine.CharacterDef
import id.hpdealfinder.pixelengine.engine.SceneSize
import id.hpdealfinder.pixelengine.engine.SpriteAnimation
import id.hpdealfinder.pixelengine.engine.TravelMode

/**
 * Katalog 13 karakter asli hasil pipeline 65 animasi dari gambar komposit.
 * Koordinat anchor diturunkan langsung dari manifest.json (ox = -3, oy = -104)
 * pada kanvas virtual 356x148.
 */
object CharacterCatalog {

    /** Kanvas virtual tempat seluruh 13 karakter berbaris rapi. */
    val SCENE = SceneSize(width = 356, height = 148)

    private data class Spec(
        val id: Int,
        val name: String,
        val anchorX: Int,
        val anchorY: Int,
        val floating: Boolean,
        val moveMode: TravelMode,
        val movePx: Int,
        val specialMode: TravelMode,
        val specialPx: Int,
        val idleTick: Int,
        val attackTick: Int,
        val ultTick: Int,
        val zBias: Int = 0,
    )

    private val SPECS = listOf(
        Spec(1,  "War Machine",     48,  58,  true,  TravelMode.FORWARD_BACK, 6, TravelMode.SIDESTEP,     6, 150, 62, 86, zBias = 0),
        Spec(2,  "Falcon",          112, 42,  true,  TravelMode.FORWARD_BACK, 6, TravelMode.SIDESTEP,     6, 128, 70, 80, zBias = 0),
        Spec(3,  "Doctor Strange",  186, 55,  true,  TravelMode.FORWARD_BACK, 4, TravelMode.NONE,         0, 172, 76, 96, zBias = 1),
        Spec(4,  "Spider-Man",      254, 64,  true,  TravelMode.FORWARD_BACK, 7, TravelMode.HOP,          9, 120, 58, 72, zBias = 0),
        Spec(5,  "Vision",          317, 49,  true,  TravelMode.FORWARD_BACK, 5, TravelMode.SIDESTEP,     5, 160, 72, 92, zBias = 0),
        Spec(6,  "Hawkeye",         26,  138, false, TravelMode.SIDESTEP,     6, TravelMode.NONE,         0, 156, 68, 88, zBias = 0),
        Spec(7,  "Scarlet Witch",   70,  138, false, TravelMode.FORWARD_BACK, 4, TravelMode.NONE,         0, 164, 74, 92, zBias = 0),
        Spec(8,  "Captain America", 117, 138, false, TravelMode.FORWARD_BACK, 6, TravelMode.FORWARD_BACK, 8, 146, 66, 84, zBias = 0),
        Spec(9,  "Thor",            165, 138, false, TravelMode.FORWARD_BACK, 5, TravelMode.NONE,         0, 158, 78, 98, zBias = 0),
        Spec(10, "Hulk",            208, 139, false, TravelMode.FORWARD_BACK, 4, TravelMode.HOP,          8, 190, 92, 108, zBias = 2),
        Spec(11, "Iron Man",        258, 138, false, TravelMode.FORWARD_BACK, 7, TravelMode.SIDESTEP,     6, 148, 64, 82, zBias = 0),
        Spec(12, "Black Widow",     292, 138, false, TravelMode.SIDESTEP,     7, TravelMode.HOP,          9, 124, 56, 76, zBias = 0),
        Spec(13, "Black Panther",   328, 138, false, TravelMode.FORWARD_BACK, 8, TravelMode.HOP,          10, 132, 54, 74, zBias = 0),
    )

    val characters: List<CharacterDef> by lazy {
        SPECS.map { spec ->
            val key = "char_%02d".format(spec.id)
            val pivot = if (spec.floating) PIVOT_FLOAT else PIVOT_GROUND
            CharacterDef(
                id = spec.id,
                name = spec.name,
                anchor = IntOffset(spec.anchorX, spec.anchorY),
                sizeMultiplier = 1,
                zOrder = spec.anchorY * 10 + spec.zBias,
                animations = mapOf(
                    AnimType.IDLE to idleAnim(key, pivot, spec.idleTick),
                    AnimType.MOVEMENT to movementAnim(
                        key, pivot, spec.moveMode, spec.movePx
                    ),
                    AnimType.ATTACK to attackAnim(key, pivot, spec.attackTick),
                    AnimType.SPECIAL to specialAnim(
                        key, pivot, spec.specialMode, spec.specialPx
                    ),
                    AnimType.ULTIMATE to ultimateAnim(key, pivot, spec.ultTick),
                ),
            )
        }
    }

    val atlasKeys: List<String> by lazy {
        characters.flatMap { it.animations.values.map(SpriteAnimation::atlasKey) }.distinct()
    }
}
