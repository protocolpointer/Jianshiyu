package com.fatloss.diary.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/**
 * 餐次照片的本地存储。
 *
 * 照片只存在应用私有目录里：卸载即消失，也不会进 CSV 导出
 * （导出的是数据，不是相册）。文件名用「日期_餐次」，所以同一天同一餐
 * 再拍一次就是覆盖，不会越攒越多。
 */
class PhotoStore(context: Context) {

    private val dir: File = File(context.filesDir, "photos").apply { mkdirs() }

    fun fileOf(name: String?): File? =
        name?.takeIf { it.isNotBlank() }?.let { File(dir, it) }?.takeIf { it.isFile }

    fun exists(name: String?): Boolean = fileOf(name) != null

    /**
     * 把相册/相机给的 Uri 复制进来并压缩。
     * 长边压到 1280px、JPEG 80，一张大约 200–300KB，四餐一天也不到 1MB。
     */
    fun save(uri: Uri, name: String): Boolean {
        return runCatching {
            val bytes = readScaledJpeg(uri) ?: return false
            File(dir, name).writeBytes(bytes)
            true
        }.getOrDefault(false)
    }

    /** 从相机临时文件保存。 */
    fun saveFromFile(source: File, name: String): Boolean {
        return runCatching {
            val bytes = compress(source) ?: return false
            File(dir, name).writeBytes(bytes)
            source.delete()
            true
        }.getOrDefault(false)
    }

    fun delete(name: String?) {
        fileOf(name)?.delete()
    }

    /** 相机用的临时文件，放在 cache 里，存完就删。 */
    fun newCameraTempFile(): File = File.createTempFile("shoot_", ".jpg", dir)

    /** 供 FileProvider 使用的 cache 目录。 */
    fun cameraTempDir(): File = dir

    private fun readScaledJpeg(uri: Uri): ByteArray? = runCatching {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val sample = sampleSize(bounds.outWidth, bounds.outHeight)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        bitmap.toJpegBytes()
    }.getOrNull()

    private fun compress(file: File): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        bitmap.toJpegBytes()
    }.getOrNull()

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / sample > MAX_EDGE) sample *= 2
        return sample
    }

    private fun Bitmap.toJpegBytes(): ByteArray {
        val scaled = if (maxOf(width, height) > MAX_EDGE) {
            val ratio = MAX_EDGE.toFloat() / maxOf(width, height)
            Bitmap.createScaledBitmap(
                this,
                (width * ratio).toInt().coerceAtLeast(1),
                (height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            this
        }
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        if (scaled !== this) scaled.recycle()
        recycle()
        return out.toByteArray()
    }

    private val appContext: Context = context.applicationContext

    companion object {
        private const val MAX_EDGE = 1280
        private const val JPEG_QUALITY = 80

        /** 照片文件名：同一天同一餐固定，重复拍摄即覆盖。 */
        fun nameFor(date: String, slot: String): String = "${date}_$slot.jpg"
    }
}
