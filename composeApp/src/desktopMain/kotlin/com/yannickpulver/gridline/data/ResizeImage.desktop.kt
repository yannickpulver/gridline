package com.yannickpulver.gridline.data

import java.awt.Color
import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

internal actual fun encodeJpeg(bytes: ByteArray): ByteArray? {
    val original = ImageIO.read(bytes.inputStream()) ?: return null
    val (width, height) = fitSize(original.width, original.height)

    // JPEG has no alpha, so draw onto an opaque white image
    val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    scaled.createGraphics().apply {
        drawImage(original.getScaledInstance(width, height, Image.SCALE_SMOOTH), 0, 0, Color.WHITE, null)
        dispose()
    }

    val writer = ImageIO.getImageWritersByFormatName("jpg").next()
    val param = writer.defaultWriteParam.apply {
        compressionMode = ImageWriteParam.MODE_EXPLICIT
        compressionQuality = JPEG_QUALITY / 100f
    }
    val output = ByteArrayOutputStream()
    ImageIO.createImageOutputStream(output).use { stream ->
        writer.output = stream
        writer.write(null, IIOImage(scaled, null, null), param)
    }
    writer.dispose()
    return output.toByteArray()
}
