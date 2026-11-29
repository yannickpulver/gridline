package com.yannickpulver.gridline.data

import kotlin.test.Test
import kotlin.test.assertEquals

class ResizeImageTest {
    @Test
    fun portraitShrinksToInstagramSize() = assertEquals(1536 to 2048, fitSize(3000, 4000))

    @Test
    fun tallImageIsLimitedByHeight() = assertEquals(1024 to 2048, fitSize(2000, 4000))

    @Test
    fun landscapeIsLimitedByWidth() = assertEquals(1536 to 1024, fitSize(6000, 4000))

    @Test
    fun smallImageKeepsItsSize() = assertEquals(500 to 400, fitSize(500, 400))
}
