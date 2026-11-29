package com.yannickpulver.gridline.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.*
import platform.Foundation.*
import platform.UIKit.*
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal actual fun encodeJpeg(bytes: ByteArray): ByteArray? {
    val image = UIImage(data = bytes.toNSData())
    val (width, height) = image.size.useContents { fitSize(width.toInt(), height.toInt()) }
    val rect = CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble())

    // JPEG has no alpha, so draw onto an opaque white canvas
    UIGraphicsBeginImageContextWithOptions(size = CGSizeMake(width.toDouble(), height.toDouble()), opaque = true, scale = 1.0)
    UIColor.whiteColor.setFill()
    UIRectFill(rect)
    image.drawInRect(rect)
    val scaled = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()

    return scaled?.let { UIImageJPEGRepresentation(it, JPEG_QUALITY / 100.0) }?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
fun ByteArray.toNSData(): NSData = memScoped {
    NSData.create(bytes = allocArrayOf(this@toNSData), length = this@toNSData.size.toULong())
}
@OptIn(ExperimentalForeignApi::class)
fun NSData.toByteArray(): ByteArray {
    return ByteArray(length.toInt()).apply {
        usePinned {
            memcpy(it.addressOf(0), bytes, length)
        }
    }
}
