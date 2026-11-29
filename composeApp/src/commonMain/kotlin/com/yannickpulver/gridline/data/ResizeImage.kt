package com.yannickpulver.gridline.data

import kotlin.math.roundToInt

/** The largest size Instagram stores feed photos at (3:4), so the grid looks as sharp as the posts. */
const val MAX_IMAGE_WIDTH = 1536
const val MAX_IMAGE_HEIGHT = 2048
const val JPEG_QUALITY = 90

/** Shrinks [bytes] to fit [MAX_IMAGE_WIDTH]×[MAX_IMAGE_HEIGHT] and encodes it as JPEG. Returns [bytes] unchanged if it can't be decoded. */
fun resizeImage(bytes: ByteArray): ByteArray =
    runCatching { encodeJpeg(bytes) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: bytes

/** Decodes [bytes], scales it to [fitSize] and encodes it as JPEG with [JPEG_QUALITY]. Transparent areas turn white. */
internal expect fun encodeJpeg(bytes: ByteArray): ByteArray?

/** Largest size within [MAX_IMAGE_WIDTH]×[MAX_IMAGE_HEIGHT] with the same aspect ratio. Never enlarges. */
internal fun fitSize(width: Int, height: Int): Pair<Int, Int> {
    val scale = minOf(1.0, MAX_IMAGE_WIDTH.toDouble() / width, MAX_IMAGE_HEIGHT.toDouble() / height)
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}
