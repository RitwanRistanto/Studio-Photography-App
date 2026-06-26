package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

object ImageProcessor {

    fun processBitmap(
        src: Bitmap,
        brightness: Float,
        contrast: Float,
        highlights: Float,
        shadows: Float,
        saturation: Float,
        warmth: Float,
        hue: Float,
        vibrance: Float,
        clarity: Float,
        sharpen: Float,
        vignette: Float,
        grain: Float
    ): Bitmap {
        val width = src.width
        val height = src.height
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        val contrastFactor = 1f + contrast / 100f
        val satFactor = 1f + saturation / 100f
        val vibranceFactor = vibrance / 100f
        val clarityFactor = clarity / 100f

        val rWarmth = warmth * 1.4f
        val gWarmth = warmth * 0.3f
        val bWarmth = -warmth * 1.2f

        val random = if (grain > 0) java.util.Random(12345) else null

        for (i in pixels.indices) {
            val color = pixels[i]
            var r = (color shr 16) and 0xFF
            var g = (color shr 8) and 0xFF
            var b = color and 0xFF

            // 1. Brightness
            if (brightness != 0f) {
                r = (r + brightness).toInt()
                g = (g + brightness).toInt()
                b = (b + brightness).toInt()
            }

            // 2. Contrast
            if (contrast != 0f) {
                r = (((r - 128) * contrastFactor) + 128).toInt()
                g = (((g - 128) * contrastFactor) + 128).toInt()
                b = (((b - 128) * contrastFactor) + 128).toInt()
            }

            var rf = r.coerceIn(0, 255).toFloat()
            var gf = g.coerceIn(0, 255).toFloat()
            var bf = b.coerceIn(0, 255).toFloat()

            // 3. Warmth
            if (warmth != 0f) {
                rf += rWarmth
                gf += gWarmth
                bf += bWarmth
            }

            // 4. Saturation
            if (saturation != 0f) {
                val lum = 0.2126f * rf + 0.7152f * gf + 0.0722f * bf
                rf = lum + (rf - lum) * satFactor
                gf = lum + (gf - lum) * satFactor
                bf = lum + (bf - lum) * satFactor
            }

            // 5. Vibrance
            if (vibrance != 0f) {
                val mx = maxOf(rf, gf, bf)
                val mn = minOf(rf, gf, bf)
                val sat = if (mx == 0f) 0f else (mx - mn) / mx
                val vf = 1f + vibranceFactor * (1f - sat)
                val lv = 0.2126f * rf + 0.7152f * gf + 0.0722f * bf
                rf = lv + (rf - lv) * vf
                gf = lv + (gf - lv) * vf
                bf = lv + (bf - lv) * vf
            }

            // 6. Hue rotation via HSL
            if (hue != 0f) {
                val hsl = rgbToHsl(rf, gf, bf)
                var h = hsl[0] + hue / 360f
                if (h < 0f) h += 1f
                if (h > 1f) h -= 1f
                val rgb = hslToRgb(h, hsl[1], hsl[2])
                rf = rgb[0]
                gf = rgb[1]
                bf = rgb[2]
            }

            // 7. Highlights & Shadows
            val lum2 = 0.2126f * rf + 0.7152f * gf + 0.0722f * bf
            if (highlights != 0f) {
                val t = maxOf(0f, (lum2 - 100f) / 155f)
                val mask = t * t * (3f - 2f * t)
                val adj = highlights * mask
                rf += adj
                gf += adj
                bf += adj
            }
            if (shadows != 0f) {
                val t = maxOf(0f, (155f - lum2) / 155f)
                val mask = t * t * (3f - 2f * t)
                val adj = shadows * mask
                rf += adj
                gf += adj
                bf += adj
            }

            // 8. Clarity
            if (clarity != 0f) {
                val avg = (rf + gf + bf) / 3f
                rf += (rf - avg) * clarityFactor * 1.5f
                gf += (gf - avg) * clarityFactor * 1.5f
                bf += (bf - avg) * clarityFactor * 1.5f
            }

            // 9. Grain
            if (random != null) {
                val noise = (random.nextFloat() - 0.5f) * grain * 2.5f
                rf += noise
                gf += noise
                bf += noise
            }

            pixels[i] = (0xFF shl 24) or
                    (rf.coerceIn(0f, 255f).toInt() shl 16) or
                    (gf.coerceIn(0f, 255f).toInt() shl 8) or
                    bf.coerceIn(0f, 255f).toInt()
        }

        val dest = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        dest.setPixels(pixels, 0, width, 0, 0, width, height)

        var finalDest = dest
        // 10. Sharpen
        if (sharpen > 0f) {
            finalDest = applySharpen(dest, sharpen)
        }

        // 11. Vignette
        if (vignette > 0f) {
            applyVignette(finalDest, vignette)
        }

        return finalDest
    }

    private fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val d = max - min
        var h = 0f
        var s = 0f
        val l = (max + min) / 2f
        if (d != 0f) {
            s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
            h = when (max) {
                rf -> ((gf - bf) / d + (if (gf < bf) 6f else 0f)) / 6f
                gf -> ((bf - rf) / d + 2f) / 6f
                else -> ((rf - gf) / d + 4f) / 6f
            }
        }
        return floatArrayOf(h, s, l)
    }

    private fun hslToRgb(h: Float, s: Float, l: Float): FloatArray {
        if (s == 0f) {
            val v = l * 255f
            return floatArrayOf(v, v, v)
        }
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        val f = { t: Float ->
            var tt = t
            if (tt < 0f) tt += 1f
            if (tt > 1f) tt -= 1f
            when {
                tt < 1f / 6f -> p + (q - p) * 6f * tt
                tt < 0.5f -> q
                tt < 2f / 3f -> p + (q - p) * (2f / 3f - tt) * 6f
                else -> p
            }
        }
        return floatArrayOf(
            f(h + 1f / 3f) * 255f,
            f(h) * 255f,
            f(h - 1f / 3f) * 255f
        )
    }

    private fun applySharpen(src: Bitmap, amount: Float): Bitmap {
        val width = src.width
        val height = src.height
        val srcPixels = IntArray(width * height)
        val destPixels = IntArray(width * height)
        src.getPixels(srcPixels, 0, width, 0, 0, width, height)

        val factor = amount / 20f * 0.5f

        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val idx = y * width + x

                val c = srcPixels[idx]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                var sumR = 0
                var sumG = 0
                var sumB = 0

                val top = srcPixels[idx - width]
                val left = srcPixels[idx - 1]
                val right = srcPixels[idx + 1]
                val bottom = srcPixels[idx + width]

                sumR += (top shr 16) and 0xFF
                sumG += (top shr 8) and 0xFF
                sumB += top and 0xFF

                sumR += (left shr 16) and 0xFF
                sumG += (left shr 8) and 0xFF
                sumB += left and 0xFF

                sumR += (right shr 16) and 0xFF
                sumG += (right shr 8) and 0xFF
                sumB += right and 0xFF

                sumR += (bottom shr 16) and 0xFF
                sumG += (bottom shr 8) and 0xFF
                sumB += bottom and 0xFF

                val sharpR = (r * 5 - sumR).coerceIn(0, 255)
                val sharpG = (g * 5 - sumG).coerceIn(0, 255)
                val sharpB = (b * 5 - sumB).coerceIn(0, 255)

                val finalR = (r + (sharpR - r) * factor).toInt().coerceIn(0, 255)
                val finalG = (g + (sharpG - g) * factor).toInt().coerceIn(0, 255)
                val finalB = (b + (sharpB - b) * factor).toInt().coerceIn(0, 255)

                destPixels[idx] = (0xFF shl 24) or (finalR shl 16) or (finalG shl 8) or finalB
            }
        }

        for (x in 0 until width) {
            destPixels[x] = srcPixels[x]
            destPixels[(height - 1) * width + x] = srcPixels[(height - 1) * width + x]
        }
        for (y in 0 until height) {
            destPixels[y * width] = srcPixels[y * width]
            destPixels[y * width + width - 1] = srcPixels[y * width + width - 1]
        }

        val dest = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        dest.setPixels(destPixels, 0, width, 0, 0, width, height)
        return dest
    }

    private fun applyVignette(bitmap: Bitmap, vignette: Float) {
        val canvas = Canvas(bitmap)
        val width = bitmap.width.toFloat()
        val height = bitmap.height.toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val radius = Math.sqrt((cx * cx + cy * cy).toDouble()).toFloat()
        val inner = radius * maxOf(0f, 1f - vignette / 60f)

        val colors = intArrayOf(
            Color.TRANSPARENT,
            Color.argb((vignette / 65f * 240f).toInt().coerceIn(0, 255), 0, 0, 0)
        )
        val stops = floatArrayOf(inner / radius, 1f)

        val gradient = RadialGradient(
            cx, cy, radius,
            colors, stops,
            Shader.TileMode.CLAMP
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradient
        }
        canvas.drawRect(0f, 0f, width, height, paint)
    }
}
