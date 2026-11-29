package com.foodscan.ai.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/**
 * Ingredient-label OCR.
 *  - English, French, Spanish (Latin script): Google ML Kit on-device text recognition.
 *  - Arabic: ML Kit does not support Arabic script, so Tesseract (tessdata_fast "ara" model,
 *    ~1.4 MB) is used. The model is downloaded once on first use and then works offline.
 */
class OcrService(private val context: Context, private val okHttp: OkHttpClient) {

    enum class Script { LATIN, ARABIC }

    class ModelDownloadException(cause: Throwable) : IOException(cause)

    private val tessRoot = File(context.filesDir, "tesseract")
    private val arabicModel = File(tessRoot, "tessdata/ara.traineddata")
    private val downloadMutex = Mutex()

    val isArabicModelReady: Boolean get() = arabicModel.exists() && arabicModel.length() > MIN_MODEL_BYTES

    suspend fun recognize(uri: Uri, script: Script): String = when (script) {
        Script.LATIN -> recognizeLatin(uri)
        Script.ARABIC -> recognizeArabic(uri)
    }

    private suspend fun recognizeLatin(uri: Uri): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, uri) }
            recognizer.process(image).await().text
        } finally {
            recognizer.close()
        }
    }

    private suspend fun recognizeArabic(uri: Uri): String {
        ensureArabicModel()
        return withContext(Dispatchers.Default) {
            val bitmap = decodeUpright(uri) ?: throw IOException("Cannot read image")
            val tess = TessBaseAPI()
            try {
                if (!tess.init(tessRoot.absolutePath, "ara")) throw IOException("Tesseract init failed")
                tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                tess.setImage(bitmap)
                tess.getUTF8Text().orEmpty()
            } finally {
                tess.recycle()
                bitmap.recycle()
            }
        }
    }

    suspend fun ensureArabicModel() = downloadMutex.withLock {
        if (isArabicModelReady) return@withLock
        withContext(Dispatchers.IO) {
            try {
                arabicModel.parentFile?.mkdirs()
                val tmp = File(arabicModel.parentFile, "ara.traineddata.part")
                val request = Request.Builder().url(ARABIC_MODEL_URL).build()
                okHttp.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val body = response.body ?: throw IOException("Empty body")
                    tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                if (tmp.length() < MIN_MODEL_BYTES) { tmp.delete(); throw IOException("Model file too small") }
                if (!tmp.renameTo(arabicModel)) throw IOException("Cannot save model")
            } catch (e: IOException) {
                throw ModelDownloadException(e)
            }
        }
    }

    /** Decodes at most ~2400 px on the long side and applies EXIF rotation (Tesseract needs upright text). */
    private fun decodeUpright(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (longSide <= 0) return null
        var sample = 1
        while (longSide / (sample * 2) >= 2400) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val rotation = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (rotation == 0f) return bitmap
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(rotation) }, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    companion object {
        private const val ARABIC_MODEL_URL = "https://github.com/tesseract-ocr/tessdata_fast/raw/main/ara.traineddata"
        private const val MIN_MODEL_BYTES = 500_000L

        /** Joins OCR lines: removes end-of-line hyphenation and line breaks inside the list. */
        fun cleanOcrText(text: String): String =
            text.replace(Regex("-\\s*\\n\\s*"), "")
                .replace(Regex("\\s*\\n\\s*"), " ")
                .replace(Regex("\\s{2,}"), " ")
                .trim()
    }
}
