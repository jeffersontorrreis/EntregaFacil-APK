package com.segepi.entregafacil.facial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Base64
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.tasks.await
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.abs
import kotlin.math.sqrt

private const val EMBEDDING_SIZE = 192
private const val FACE_INPUT_SIZE = 112
private const val MODEL_FILE_NAME = "mobilefacenet.tflite"
private const val MAX_DETECTION_SIZE = 640

enum class BrightnessLevel { TOO_DARK, OK, TOO_BRIGHT }

data class FaceGuidanceResult(
    val faceDetected: Boolean = false,
    val isCentered: Boolean = false,
    val isProperSize: Boolean = false,
    val tooClose: Boolean = false,
    val brightnessLevel: BrightnessLevel = BrightnessLevel.OK,
    val verticalOffset: Float = 0f,
    val horizontalOffset: Float = 0f
) {
    val isReady: Boolean
        get() = faceDetected && isCentered && isProperSize && brightnessLevel == BrightnessLevel.OK
}

class FaceEmbeddingProcessor(context: Context) {

    private val detector: FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .build()
    )

    private val interpreter: Interpreter? = try {
        val model = loadModelFile(context, MODEL_FILE_NAME)
        Interpreter(model)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }

    val isModelLoaded: Boolean
        get() = interpreter != null

    suspend fun detectAndEmbed(bitmap: Bitmap): FloatArray? {
        if (interpreter == null) return null
        val scaled = scaleDown(bitmap, MAX_DETECTION_SIZE)
        return try {
            val inputImage = InputImage.fromBitmap(scaled, 0)
            val faces = detector.process(inputImage).await()
            if (faces.isEmpty()) return null
            val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return null
            val cropped = cropAndResize(scaled, face.boundingBox) ?: return null
            runModel(cropped)
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    suspend fun analyzeForGuidance(bitmap: Bitmap): FaceGuidanceResult {
        val brightness = checkBrightness(bitmap)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val faces = detector.process(inputImage).await()

        if (faces.isEmpty()) return FaceGuidanceResult(brightnessLevel = brightness)

        val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }!!
        val box = face.boundingBox

        val faceCenterX = box.exactCenterX() / bitmap.width
        val faceCenterY = box.exactCenterY() / bitmap.height
        val faceWidthRatio = box.width().toFloat() / bitmap.width

        val horizontalOffset = faceCenterX - 0.5f
        val verticalOffset = faceCenterY - 0.5f

        val isCentered = abs(horizontalOffset) < 0.15f && abs(verticalOffset) < 0.15f
        val tooClose = faceWidthRatio > 0.70f
        val isProperSize = faceWidthRatio in 0.25f..0.70f

        return FaceGuidanceResult(
            faceDetected = true,
            isCentered = isCentered,
            isProperSize = isProperSize,
            tooClose = tooClose,
            brightnessLevel = brightness,
            verticalOffset = verticalOffset,
            horizontalOffset = horizontalOffset
        )
    }

    fun checkBrightness(bitmap: Bitmap): BrightnessLevel {
        val scaled = Bitmap.createScaledBitmap(bitmap, 64, 64, false)
        val pixels = IntArray(scaled.width * scaled.height)
        scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        var sum = 0L
        for (pixel in pixels) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            sum += (0.299 * r + 0.587 * g + 0.114 * b).toLong()
        }
        val avg = sum / pixels.size
        return when {
            avg < 60 -> BrightnessLevel.TOO_DARK
            avg > 210 -> BrightnessLevel.TOO_BRIGHT
            else -> BrightnessLevel.OK
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxSize: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxSize && h <= maxSize) return bitmap
        val scale = maxSize.toFloat() / maxOf(w, h)
        return Bitmap.createScaledBitmap(bitmap, (w * scale).toInt(), (h * scale).toInt(), true)
    }

    private fun cropAndResize(bitmap: Bitmap, box: Rect): Bitmap? {
        val x = box.left.coerceAtLeast(0)
        val y = box.top.coerceAtLeast(0)
        val width = box.width().coerceAtMost(bitmap.width - x).coerceAtLeast(1)
        val height = box.height().coerceAtMost(bitmap.height - y).coerceAtLeast(1)
        if (x + width > bitmap.width || y + height > bitmap.height) return null
        val cropped = Bitmap.createBitmap(bitmap, x, y, width, height)
        return Bitmap.createScaledBitmap(cropped, FACE_INPUT_SIZE, FACE_INPUT_SIZE, true)
    }

    private fun runModel(bitmap: Bitmap): FloatArray {
        val input = Array(1) { Array(FACE_INPUT_SIZE) { Array(FACE_INPUT_SIZE) { FloatArray(3) } } }
        for (row in 0 until FACE_INPUT_SIZE) {
            for (col in 0 until FACE_INPUT_SIZE) {
                val pixel = bitmap.getPixel(col, row)
                input[0][row][col][0] = (((pixel shr 16) and 0xFF) / 127.5f) - 1.0f
                input[0][row][col][1] = (((pixel shr 8) and 0xFF) / 127.5f) - 1.0f
                input[0][row][col][2] = ((pixel and 0xFF) / 127.5f) - 1.0f
            }
        }
        val output = Array(1) { FloatArray(EMBEDDING_SIZE) }
        interpreter!!.run(input, output)
        return output[0]
    }

    fun toBase64(embedding: FloatArray): String {
        val buffer = ByteBuffer.allocate(embedding.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        embedding.forEach { buffer.putFloat(it) }
        return Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
    }

    fun fromBase64(str: String): FloatArray {
        val bytes = Base64.decode(str, Base64.NO_WRAP)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(EMBEDDING_SIZE) { buffer.float }
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0.0f; var normA = 0.0f; var normB = 0.0f
        for (i in a.indices) {
            dot += a[i] * b[i]; normA += a[i] * a[i]; normB += b[i] * b[i]
        }
        if (normA == 0.0f || normB == 0.0f) return 0.0f
        return dot / (sqrt(normA) * sqrt(normB))
    }

    private fun loadModelFile(context: Context, fileName: String): MappedByteBuffer {
        val fd = context.assets.openFd(fileName)
        return FileInputStream(fd.fileDescriptor).channel.map(
            FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength
        )
    }

    fun close() {
        interpreter?.close()
        detector.close()
    }
}
