// Unit tests for IconToneExtractor: dominant hue extraction on solid/mixed/gray/transparent
// bitmaps and pixel arrays, plus dark/light/neutral HSL tonal icon palette derivation.
//
// IconToneExtractor birim testleri: tek renkli/karışık/gri/saydam bitmap ve piksel dizilerinden
// baskın renk tonu çıkarma ve koyu/açık/nötr HSL ton paleti türetme.
package com.shurai.ruby.core.designsystem.icon

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class IconToneExtractorTest {

    @Test
    fun solidRedBitmapLandsInRedHueBucket() {
        val bitmap = solidBitmap(AndroidColor.RED)
        val hue = extractDominantHue(bitmap)
        assertNotNull(hue)
        assertEquals(0f, hue!!, 0.01f)
    }

    @Test
    fun solidGreenAndBlueBitmapsLandInExpectedBuckets() {
        assertEquals(120f, extractDominantHue(solidBitmap(AndroidColor.GREEN))!!, 0.01f)
        assertEquals(240f, extractDominantHue(solidBitmap(AndroidColor.BLUE))!!, 0.01f)
    }

    @Test
    fun grayAndTransparentBitmapsReturnNeutralNull() {
        assertNull(extractDominantHue(solidBitmap(AndroidColor.GRAY)))
        assertNull(extractDominantHue(solidBitmap(AndroidColor.DKGRAY)))
        assertNull(extractDominantHue(solidBitmap(AndroidColor.WHITE)))
        assertNull(extractDominantHue(solidBitmap(AndroidColor.BLACK)))
        assertNull(extractDominantHue(solidBitmap(AndroidColor.TRANSPARENT)))
    }

    @Test
    fun ignoresLowSaturationGrayBackgroundAndPicksColoredCenter() {
        val size = 64
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFF7A7A7A.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.BLUE }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.25f, paint)

        val hue = extractDominantHue(bitmap)
        assertNotNull(hue)
        assertEquals(240f, hue!!, 0.01f)
    }

    @Test
    fun redWrapAroundNear358DegreesLandsInRedBucketZero() {
        // #FF000D has hue ~357°; bucket 0 wraps 355°..5° so reds stay unified.
        // #FF000D ~357° tonundadır; 0. kova 355°..5° aralığını sararak kırmızıları birleştirir.
        val pixels = IntArray(16) { 0xFFFF000D.toInt() }
        assertEquals(0f, extractDominantHue(pixels)!!, 0.01f)
    }

    @Test
    fun tonalColorsRespectDarkAndLightContrast() {
        val darkRed = tonalIconColors(hue = 0f, dark = true)
        val lightRed = tonalIconColors(hue = 0f, dark = false)
        val darkNeutral = tonalIconColors(hue = null, dark = true)

        assertTrue(darkRed.glyph.red > darkRed.background.red)
        assertTrue(lightRed.background.red > lightRed.glyph.red)
        // Neutral keeps R, G, B close together (S = 0.06).
        // Nötrde R, G, B birbirine yakındır (S = 0.06).
        val spread = maxOf(darkNeutral.background.red, darkNeutral.background.green, darkNeutral.background.blue) -
            minOf(darkNeutral.background.red, darkNeutral.background.green, darkNeutral.background.blue)
        assertTrue(spread < 0.08f)
    }

    private fun solidBitmap(color: Int, size: Int = 64): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(color)
        return bmp
    }
}
