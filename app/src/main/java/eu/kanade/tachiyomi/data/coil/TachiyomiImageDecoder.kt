package eu.kanade.tachiyomi.data.coil

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import ca.mpreg.imagedecoder.ImageDecoder
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.DecodeUtils
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.request.bitmapConfig
import okio.BufferedSource
import tachiyomi.core.common.util.system.ImageUtil

/**
 * A [Decoder] that uses [ImageDecoder] to decode images that are not supported by the system
 * (AVIF, JXL, HEIF, JPEG 2000), or any image when [customDecoder] is requested.
 *
 * Backed by `ca.mpreg:imagedecoder`, the decoder the WebGPU reader uses as well. Unlike the
 * tachiyomiorg decoder it replaces, it neither crops borders nor applies a display profile while
 * decoding: the classic reader's subsampling view still does both for the images it shows.
 */
class TachiyomiImageDecoder(private val resources: ImageSource, private val options: Options) : Decoder {

    override suspend fun decode(): DecodeResult {
        // Copied out while the frame's native memory is still alive. HDR frames are half-float RGBA.
        val fullBitmap = resources.source().use { source ->
            ImageDecoder.open(source.inputStream()).use { dec ->
                val hdr = dec.isHdr
                dec.decodeNext().use { frame ->
                    check(frame.width > 0 && frame.height > 0) { "Failed to decode image" }
                    val config = if (hdr) Bitmap.Config.RGBA_F16 else Bitmap.Config.ARGB_8888
                    createBitmap(frame.width, frame.height, config).also { bitmap ->
                        frame.image.rewind()
                        bitmap.copyPixelsFromBuffer(frame.image)
                    }
                }
            }
        }

        val srcWidth = fullBitmap.width
        val srcHeight = fullBitmap.height

        val dstWidth = options.size.widthPx(options.scale) { srcWidth }
        val dstHeight = options.size.heightPx(options.scale) { srcHeight }

        val sampleSize = DecodeUtils.calculateInSampleSize(
            srcWidth = srcWidth,
            srcHeight = srcHeight,
            dstWidth = dstWidth,
            dstHeight = dstHeight,
            scale = options.scale,
        )

        // sampleSize is a power of two, matching BitmapFactory's inSampleSize.
        var bitmap = if (sampleSize > 1) {
            fullBitmap.scale(
                (srcWidth / sampleSize).coerceAtLeast(1),
                (srcHeight / sampleSize).coerceAtLeast(1),
            ).also { fullBitmap.recycle() }
        } else {
            fullBitmap
        }

        if (options.bitmapConfig == Bitmap.Config.HARDWARE && ImageUtil.canUseHardwareBitmap(bitmap)) {
            val hwBitmap = bitmap.copy(Bitmap.Config.HARDWARE, false)
            if (hwBitmap != null) {
                bitmap.recycle()
                bitmap = hwBitmap
            }
        }

        return DecodeResult(
            image = bitmap.asImage(),
            isSampled = sampleSize > 1,
        )
    }

    class Factory : Decoder.Factory {

        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder? {
            return if (options.customDecoder || isApplicable(result.source.source())) {
                TachiyomiImageDecoder(result.source, options)
            } else {
                null
            }
        }

        private fun isApplicable(source: BufferedSource): Boolean {
            val type = source.peek().inputStream().use {
                ImageUtil.findImageType(it)
            }
            return when (type) {
                ImageUtil.ImageType.AVIF,
                ImageUtil.ImageType.JXL,
                ImageUtil.ImageType.HEIF,
                ImageUtil.ImageType.JP2,
                -> true
                else -> false
            }
        }

        override fun equals(other: Any?) = other is Factory

        override fun hashCode() = javaClass.hashCode()
    }
}
