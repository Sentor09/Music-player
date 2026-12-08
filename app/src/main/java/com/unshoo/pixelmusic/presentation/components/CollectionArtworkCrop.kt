package com.unshoo.pixelmusic.presentation.components

import android.graphics.Bitmap
import android.graphics.Color
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.abs

/** Removes paired solid-color bands baked into embedded covers. */
internal object CollectionArtworkCrop : Transformation {
    override val cacheKey = "collection-artwork-crop-v2"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (minOf(input.width, input.height) < 32) return input

        val (left, right) = pairedBands(input.width, input.height, input::getPixel)
        val (top, bottom) = pairedBands(input.height, input.width) { y, x -> input.getPixel(x, y) }
        if (left + right + top + bottom == 0) return input
        return Bitmap.createBitmap(
            input, left, top, input.width - left - right, input.height - top - bottom,
        )
    }

    private fun pairedBands(length: Int, crossLength: Int, pixel: (Int, Int) -> Int): Pair<Int, Int> {
        val samples = IntArray(9) { crossLength * (8 + 3 * it) / 40 }
        val maxBand = length * 42 / 100
        val first = solidBandWidth(samples, maxBand) { offset, sample -> pixel(offset, sample) }
        val last = solidBandWidth(samples, maxBand) { offset, sample -> pixel(length - 1 - offset, sample) }
        val minBand = (length / 24).coerceAtLeast(2)
        if (first !in minBand until maxBand || last !in minBand until maxBand) return 0 to 0
        if (abs(first - last) > minBand) return 0 to 0

        // Step past slight compression bleed where the cover meets the band.
        val inset = (length / 200).coerceAtLeast(1)
        return (first + inset) to (last + inset)
    }

    private fun solidBandWidth(samples: IntArray, limit: Int, pixel: (Int, Int) -> Int): Int {
        val color = pixel(0, samples[samples.size / 2])
        return (0 until limit).firstOrNull { offset ->
            samples.count { nearColor(pixel(offset, it), color) } < samples.size - 1
        } ?: limit
    }

    private fun nearColor(first: Int, second: Int): Boolean =
        abs(Color.alpha(first) - Color.alpha(second)) <= 12 &&
            abs(Color.red(first) - Color.red(second)) <= 12 &&
            abs(Color.green(first) - Color.green(second)) <= 12 &&
            abs(Color.blue(first) - Color.blue(second)) <= 12
}
