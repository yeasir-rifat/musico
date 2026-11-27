package io.github.yeasirrifat.musico.android

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.compose.ui.unit.IntSize
import io.github.yeasirrifat.musico.imageloader.DecodedImage
import io.github.yeasirrifat.musico.imageloader.ImageFetcher
import io.github.yeasirrifat.musico.imageloader.ImageLoadException
import io.github.yeasirrifat.musico.imageloader.ImageScale
import io.github.yeasirrifat.musico.imageloader.Retention
import io.github.yeasirrifat.musico.imageloader.decodeChecked
import io.github.yeasirrifat.musico.imageloader.decodeScaled
import io.github.yeasirrifat.musico.mediastore.BetterMediaStore
import io.github.yeasirrifat.musico.ui.VideoFrameExtractor
import io.github.yeasirrifat.musico.ui.VideoFrameUnavailableException
import io.github.yeasirrifat.musico.ui.YoutubeArt
import io.github.yeasirrifat.musico.ui.fallbackArtBitmap
import kmpcommon.log.Logger
import kmpcommon.uri.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer

/**
 * The `art:` resolver for a build whose bundled ffmpeg binary is missing (`libffmpeg.so` absent from
 * the native library dir, e.g. an ABI the pack was not built for): the same urls as
 * [io.github.yeasirrifat.musico.ui.mediaStoreArtFetcher], answered by the platform instead.
 *
 * - `art://yt/<id>`, and a library item tagged with a video id: the YouTube thumbnail (no ffmpeg needed).
 * - an embedded cover: [MediaMetadataRetriever.getEmbeddedPicture].
 * - a video frame: [frame] (the platform decoder).
 * - nothing resolvable, or any failure: the same branded [fallbackArtBitmap], so a view is never empty.
 *
 * Source order, retention of the fallback and the never-fail-the-caller contract mirror the ffmpeg
 * fetcher; unlike it, nothing is cached on disk here (the loader's own scaled cache still applies).
 */
fun nativeArtFetcher(
    context: Context,
    store: BetterMediaStore,
    youtubeArt: YoutubeArt,
    frame: VideoFrameExtractor,
    logger: Logger,
    maxImageBytes: Long = 32L * 1024 * 1024,
): ImageFetcher {
    val resolver = NativeArt(context.applicationContext, store, youtubeArt, frame, maxImageBytes)
    return ImageFetcher { uri, size, scale ->
        if (uri.scheme?.toString() != "art") return@ImageFetcher null
        try {
            resolver.resolve(uri, size, scale)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val reason = (e as? ImageLoadException)?.reason
            val expected = reason == ImageLoadException.Reason.NotFound
            logger.log(if (expected) Logger.Level.DEBUG else Logger.Level.WARN, "art failed, fallback art shown: $uri", e)
            val bitmap = try {
                withContext(Dispatchers.Default) { fallbackArtBitmap(uri.toString(), size.width, size.height) }
            } catch (drawing: Exception) {
                drawing.addSuppressed(e)
                throw drawing
            }
            // A lasting answer (nothing there) stays in memory; a transient one (unreadable now) is asked again.
            DecodedImage(bitmap, bitmap.width, bitmap.height, if (expected) Retention.Memory else Retention.None)
        }
    }
}

private class NativeArt(
    private val context: Context,
    private val store: BetterMediaStore,
    private val youtubeArt: YoutubeArt,
    private val frame: VideoFrameExtractor,
    private val maxImageBytes: Long,
) {
    suspend fun resolve(uri: Uri, size: IntSize, scale: ImageScale): DecodedImage? {
        val url = uri.toString()
        return when (uri.authority?.toString()) {
            "yt" -> {
                val videoId = uri.path.toString().substringAfterLast('/').takeIf { it.isNotEmpty() } ?: throw malformed(url)
                youtubeArt.load(videoId, size, scale)
            }
            "file" -> {
                val file = uri.queryParamValue("uri")?.let { Uri.parse(it) } ?: throw malformed(url)
                when (uri.queryParamValue("kind")?.toString()) {
                    "cover" -> decode(embeddedCover(file, url), url, size, scale)
                    "frame" -> decode(videoFrame(file, url), url, size, scale)
                    else -> throw ImageLoadException(ImageLoadException.Reason.NotFound, "file has no artwork source: $url")
                }
            }
            "pic" -> {
                val id = uri.path.toString().substringAfterLast('/').toLongOrNull() ?: throw malformed(url)
                val item = store.findItem(id)
                    ?: throw ImageLoadException(ImageLoadException.Reason.NotFound, "no media item for art uri: $url")
                fromLibraryItem(item.uri, item.thumbnailStreamIndex != null, item.youtubeVid, item.videoCodec != null, url, size, scale)
            }
            else -> null
        }
    }

    /** Same order as the ffmpeg fetcher: embedded cover, then the tagged video's thumbnail, then a frame. */
    private suspend fun fromLibraryItem(
        file: Uri,
        hasCover: Boolean,
        youtubeVid: String?,
        hasVideo: Boolean,
        url: String,
        size: IntSize,
        scale: ImageScale,
    ): DecodedImage {
        var lastMissing: ImageLoadException? = null
        fun missed(e: ImageLoadException) {
            if (e.reason != ImageLoadException.Reason.NotFound) throw e
            lastMissing?.let(e::addSuppressed)
            lastMissing = e
        }
        if (hasCover) {
            try {
                return decode(embeddedCover(file, url), url, size, scale)
            } catch (e: ImageLoadException) {
                missed(e)
            }
        }
        if (youtubeVid != null) {
            try {
                return youtubeArt.load(youtubeVid, size, scale)
            } catch (e: ImageLoadException) {
                missed(e)
            }
        }
        if (hasVideo) {
            try {
                return decode(videoFrame(file, url), url, size, scale)
            } catch (e: ImageLoadException) {
                missed(e)
            }
        }
        throw lastMissing ?: ImageLoadException(ImageLoadException.Reason.NotFound, "media item has no artwork source: $url")
    }

    private suspend fun embeddedCover(file: Uri, url: String): ByteArray = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, android.net.Uri.parse(file.toString()))
            retriever.embeddedPicture
                ?: throw ImageLoadException(ImageLoadException.Reason.NotFound, "no embedded picture: $url")
        } finally {
            releaseQuietly(retriever)
        }
    }

    private suspend fun videoFrame(file: Uri, url: String): ByteArray = withContext(Dispatchers.IO) {
        val source = try {
            frame.extract(file)
        } catch (e: VideoFrameUnavailableException) {
            throw ImageLoadException(ImageLoadException.Reason.NotFound, "platform decoder has no frame: $url", e)
        }
        try {
            Buffer().also { it.writeAll(source) }.readByteArray()
        } finally {
            source.close()
        }
    }

    private suspend fun decode(bytes: ByteArray, url: String, size: IntSize, scale: ImageScale): DecodedImage {
        if (bytes.size > maxImageBytes) {
            throw ImageLoadException(ImageLoadException.Reason.Undecodable, "embedded art exceeds the $maxImageBytes-byte cap: $url")
        }
        return decodeChecked(url) { decodeScaled(bytes, size, scale) }
    }

    /** A failed release must not replace the picture or the real error (the retriever is a one-shot native handle). */
    private fun releaseQuietly(retriever: MediaMetadataRetriever) {
        try {
            retriever.release()
        } catch (e: java.io.IOException) {
            // Documented fire-and-forget cleanup: the result is already in hand.
        }
    }

    private fun malformed(url: String) = ImageLoadException(ImageLoadException.Reason.Unsupported, "malformed art uri: $url")
}
