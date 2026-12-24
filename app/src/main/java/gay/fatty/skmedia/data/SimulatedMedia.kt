package gay.fatty.skmedia.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/**
 * Debug-only simulated gallery files. All generation/reset logic lives in this file so the
 * simulation can be removed without touching the rest of the app.
 *
 * The optional sample image is loaded from assets/debug_simulated/sample.jpg. That folder is
 * git-ignored so real device media is never committed to the public repository; when the asset
 * is missing the generator falls back to colored placeholder images.
 */
object SimulatedMedia {
    const val COUNT = 60
    private const val DIR_NAME = "simulated_media"
    private const val SAMPLE_ASSET = "debug_simulated/sample.jpg"
    private const val SIZE = 640

    fun directory(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, DIR_NAME)
    }

    fun countExisting(context: Context): Int {
        val dir = directory(context)
        return dir.listFiles()?.count { it.isFile && MediaTypes.kindOf(it.name) != null } ?: 0
    }

    fun ensure(context: Context): Int {
        val dir = directory(context)
        if (!dir.exists()) return reset(context)
        // Never regenerate files that were moved into albums: only an explicit reset recreates them.
        return countExisting(context)
    }

    fun reset(context: Context): Int {
        val dir = directory(context)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        dir.mkdirs()

        val sample = runCatching {
            context.assets.open(SAMPLE_ASSET).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()

        val baseTime = System.currentTimeMillis()
        try {
            for (index in 0 until COUNT) {
                val file = File(dir, fileName(index))
                writeImage(file, sample, index)
                file.setLastModified(baseTime - index * 60_000L)
            }
        } finally {
            sample?.recycle()
        }
        return COUNT
    }

    private fun fileName(index: Int): String {
        val number = (index + 1).toString().padStart(2, '0')
        return when (index % 8) {
            0 -> "模拟图片_$number.jpg"
            1 -> "这是一个比较长的模拟文件名_用来检查三行省略显示效果_$number.jpg"
            2 -> "AI角色 - 模拟相册测试_$number.jpg"
            3 -> "simulated_media_very_long_filename_for_ellipsis_check_$number.jpg"
            4 -> "胖熊🐻_街拍🎞️_模拟文件_$number.jpg"
            5 -> "短名$number.jpg"
            6 -> "Yimen @SAMO_pup 萨摩耶终末旅行_模拟_$number.jpg"
            else -> "simulated_file_$number.jpg"
        }
    }

    private fun writeImage(file: File, sample: Bitmap?, index: Int) {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (sample != null) {
            val side = minOf(sample.width, sample.height)
            val left = (sample.width - side) / 2
            val top = (sample.height - side) / 2
            val src = Rect(left, top, left + side, top + side)
            val dst = Rect(0, 0, SIZE, SIZE)
            canvas.drawBitmap(
                sample,
                src,
                dst,
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
            )
            canvas.drawRect(
                0f,
                0f,
                SIZE.toFloat(),
                SIZE.toFloat(),
                Paint().apply { color = Color.argb(120, 0, 0, 0) },
            )
        } else {
            val hue = (index * 37) % 360
            canvas.drawColor(Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.45f, 0.75f)))
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            textSize = 140f
        }
        canvas.drawText((index + 1).toString(), SIZE / 2f, SIZE * 0.55f, textPaint)
        textPaint.textSize = 48f
        canvas.drawText("SIMULATED", SIZE / 2f, SIZE * 0.68f, textPaint)

        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)
        }
        bitmap.recycle()
    }
}
