package io.github.yeasirrifat.musico.android

import android.content.Context
import android.media.MediaMetadataRetriever
import io.github.yeasirrifat.musico.ui.fileArtUrl
import kmpcommon.WorkerThread
import kmpcommon.log.Logger
import java.io.IOException

/**
 * The `art://file` url for a file opened from another app ("Open with"): the one place that decides
 * which artwork source an external file has, so the queue item carries it from the start and every
 * surface (Mini Player, Now Playing, notification, session, widget) resolves the same image.
 *
 * The platform retriever answers cheaply whether the file embeds a cover or carries a video track;
 * the art fetcher then extracts that source at each view's size. A file with neither gets the
 * `none` kind, which the fetcher answers with the branded fallback art. A source the app cannot
 * read (the sender's grant is gone, an undecodable container) is logged and gets the same
 * fallback, so artwork can never get in the way of playback.
 */
@WorkerThread
fun externalFileArtUrl(context: Context, uri: android.net.Uri, logger: Logger?): String {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val hasCover = retriever.embeddedPicture != null
        val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
        return fileArtUrl(uri.toString(), hasCover = hasCover, youtubeVid = null, hasVideo = hasVideo)
    } catch (e: RuntimeException) {
        // SecurityException (no read grant) and IllegalArgumentException/IllegalStateException (unreadable source).
        logger?.log(Logger.Level.WARN, "external file artwork probe failed, fallback art used: $uri", e)
        return fileArtUrl(uri.toString(), hasCover = false, youtubeVid = null, hasVideo = false)
    } finally {
        try {
            retriever.release()
        } catch (e: IOException) {
            logger?.log(Logger.Level.WARN, "artwork probe release failed: $uri", e)
        }
    }
}
