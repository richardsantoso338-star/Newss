package id.hpdealfinder.pixelengine.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Hasil pemuatan atlas, termasuk daftar file yang gagal dimuat. */
data class AtlasBundle(
    val atlases: Map<String, ImageBitmap>,
    val missing: List<String>,
) {
    val isUsable: Boolean get() = atlases.isNotEmpty()
}

object AtlasLoader {

    private const val ASSET_DIR = "atlas"

    /**
     * Memuat semua atlas PNG dari assets/atlas/ dengan inScaled = false
     * dan ARGB_8888 supaya piksel tetap tajam 1:1.
     */
    suspend fun loadAll(
        context: Context,
        keys: Collection<String>,
    ): AtlasBundle = withContext(Dispatchers.IO) {
        val loaded = LinkedHashMap<String, ImageBitmap>(keys.size)
        val missing = mutableListOf<String>()

        for (key in keys.distinct()) {
            val bitmap = runCatching { decode(context, key) }.getOrNull()
            if (bitmap == null) {
                missing += key
            } else {
                loaded[key] = bitmap.asImageBitmap()
            }
        }
        AtlasBundle(loaded, missing)
    }

    @Throws(IOException::class)
    private fun decode(context: Context, key: String): Bitmap {
        val path = "$ASSET_DIR/$key.png"
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inDither = false
            inMutable = false
        }
        context.assets.open(path).use { stream ->
            return BitmapFactory.decodeStream(stream, null, options)
                ?: throw IOException("Gagal decode $path")
        }
    }

    /**
     * Memeriksa bahwa tiap atlas cukup besar untuk seluruh cell animasi yang dirujuk.
     */
    fun validate(
        atlases: Map<String, ImageBitmap>,
        characters: List<CharacterDef>,
    ): List<String> {
        val problems = mutableListOf<String>()
        for (def in characters) {
            for ((type, anim) in def.animations) {
                val atlas = atlases[anim.atlasKey]
                if (atlas == null) {
                    problems += "${def.name}/$type: atlas '${anim.atlasKey}' tidak ada"
                    continue
                }
                for ((i, f) in anim.frames.withIndex()) {
                    val right = (f.col + 1) * anim.frameWidth
                    val bottom = (f.row + 1) * anim.frameHeight
                    if (right > atlas.width || bottom > atlas.height) {
                        problems += "${def.name}/$type frame $i di luar atlas " +
                            "(butuh ${right}x${bottom}, atlas ${atlas.width}x${atlas.height})"
                        break
                    }
                }
            }
        }
        return problems
    }
}
