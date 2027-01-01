package com.launchermaster.creador

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.launchermaster.creador.core.Design
import java.io.File
import java.util.UUID

/** Un modelo guardado. [skin] es la piel propia de 64x64, si la persona puso una. */
data class Saved(val id: String, val design: Design, val skin: IntArray? = null)

/** Guarda los modelos en la memoria privada de la app */
class Shelf(private val dir: File) {
    init { dir.mkdirs() }

    fun all(): List<Saved> = dir.listFiles { f -> f.extension == "txt" }.orEmpty().sortedByDescending { it.lastModified() }.mapNotNull { f ->
        val design = runCatching { Design.load(f.readText()) }.getOrNull() ?: return@mapNotNull null
        val skin = File(dir, f.nameWithoutExtension + ".png").takeIf { it.exists() }?.let { readSkin(it.readBytes()) }
        Saved(f.nameWithoutExtension, design, skin)
    }

    fun fresh(design: Design) = Saved(UUID.randomUUID().toString(), design)

    fun save(s: Saved) {
        // Primero en otro archivo: si algo falla a la mitad, el anterior queda completo
        val part = File(dir, s.id + ".part"); part.writeText(s.design.save()); part.renameTo(File(dir, s.id + ".txt"))
        val png = File(dir, s.id + ".png")
        if (s.skin == null) png.delete()
        else if (!png.exists()) png.outputStream().use { o -> Bitmap.createBitmap(s.skin, 64, 64, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, o) }
    }

    fun delete(id: String) { File(dir, "$id.txt").delete(); File(dir, "$id.png").delete() }

    fun dropSkin(id: String) { File(dir, "$id.png").delete() }

    companion object {
        /** Solo acepta pieles de 64x64, el tamaño normal del juego */
        fun readSkin(data: ByteArray): IntArray? {
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, size)
            if (size.outWidth != 64 || size.outHeight != 64) return null
            val b = BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inScaled = false; inPremultiplied = false }) ?: return null
            return IntArray(64 * 64).also { b.getPixels(it, 0, 64, 0, 0, 64, 64) }
        }
    }
}
