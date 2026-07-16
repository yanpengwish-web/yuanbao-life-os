package com.yuanbao.finance.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import java.io.Closeable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class RecognizedTextLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerY: Int get() = top + (bottom - top) / 2
}

data class RecognizedScreenshot(
    val fullText: String,
    val lines: List<RecognizedTextLine>
) {
    /** Stable top-to-bottom/left-to-right order for parsers and diagnostics. */
    fun orderedLineTexts(): List<String> = lines
        .sortedWith(compareBy<RecognizedTextLine> { it.top }.thenBy { it.left })
        .map { it.text }
        .ifEmpty { fullText.lineSequence().toList() }
}

/** Thin coroutine wrapper around bundled ML Kit Chinese text recognition. */
class ScreenshotTextRecognizer(
    private val recognizer: TextRecognizer = TextRecognition.getClient(
        ChineseTextRecognizerOptions.Builder().build()
    )
) : Closeable {
    suspend fun recognize(bitmap: Bitmap, rotationDegrees: Int = 0): RecognizedScreenshot {
        require(rotationDegrees in setOf(0, 90, 180, 270)) {
            "Rotation must be 0, 90, 180, or 270 degrees"
        }
        return recognize(InputImage.fromBitmap(bitmap, rotationDegrees))
    }

    suspend fun recognize(image: InputImage): RecognizedScreenshot =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result.toScreenshot())
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
                .addOnCanceledListener { continuation.cancel() }
        }

    suspend fun recognizePortfolio(
        bitmap: Bitmap,
        sourceHint: ScreenshotSource = ScreenshotSource.UNKNOWN,
        parser: PortfolioScreenshotParser = PortfolioScreenshotParser(),
        rotationDegrees: Int = 0
    ): ScreenshotParseResult = parser.parse(recognize(bitmap, rotationDegrees), sourceHint)

    override fun close() {
        recognizer.close()
    }
}

private fun Text.toScreenshot(): RecognizedScreenshot {
    val recognizedLines = textBlocks.flatMap { block ->
        block.lines.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            RecognizedTextLine(
                text = line.text,
                left = box.left,
                top = box.top,
                right = box.right,
                bottom = box.bottom
            )
        }
    }
    return RecognizedScreenshot(fullText = text, lines = recognizedLines)
}

