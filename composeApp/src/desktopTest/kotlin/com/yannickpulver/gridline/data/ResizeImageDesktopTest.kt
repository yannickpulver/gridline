package com.yannickpulver.gridline.data

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

class ResizeImageDesktopTest {
    @Test
    fun transparentPngBecomesInstagramSizedJpeg() {
        val png = ByteArrayOutputStream().also {
            ImageIO.write(BufferedImage(3000, 4000, BufferedImage.TYPE_INT_ARGB), "png", it)
        }.toByteArray()

        val result = resizeImage(png)

        val reader = ImageIO.getImageReaders(ImageIO.createImageInputStream(result.inputStream())).next()
        assertEquals("JPEG", reader.formatName.uppercase())
        val image = ImageIO.read(result.inputStream())
        assertEquals(1536 to 2048, image.width to image.height)
        assertEquals(0xFFFFFF, image.getRGB(0, 0) and 0xFFFFFF)
    }
}
