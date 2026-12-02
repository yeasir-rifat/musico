package io.github.yeasirrifat.musico.ui

import io.github.yeasirrifat.musico.dynamicengine.DynamicEngineManager
import io.github.yeasirrifat.musico.dynamicengine.yt.YtFeedItem
import io.github.yeasirrifat.musico.dynamicengine.yt.YtFeedPage
import io.github.yeasirrifat.musico.dynamicengine.yt.playlistQueue
import io.github.yeasirrifat.musico.dynamicengine.yt.queueContinuation
import io.github.yeasirrifat.musico.dynamicengine.yt.startRadioQueue
import io.github.yeasirrifat.musico.dynamicengine.yt.watchNext
import io.github.yeasirrifat.musico.player.PlayableItem
import io.github.yeasirrifat.musico.player.QueueSource
import kmpcommon.log.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import projectcommon.json.int
import projectcommon.json.intOrNull
import projectcommon.json.string

/**
 * A queue growing through the engine's /next pages: a video's related videos (YouTube's "Up next"), its
 * radio, or a playlist page's list past what the page had loaded. Videos already queued are skipped; it ends when a page brings no
 * continuation (a radio YouTube can't start ends after its related videos).
 */
internal class NextQueueSource private constructor(
    private val engines: DynamicEngineManager,
    private var step: Step?,
    totalCount: Int?,
    queuedVideoIds: Collection<String>,
    private val log: Logger?,
) : QueueSource {
    private sealed interface Step {
        data class Radio(val videoId: String) : Step

        /** [url] is a playlist page's engine link, round-tripped verbatim. */
        data class Playlist(val url: String, val videoId: String, val index: Int) : Step

        data class Continue(val token: String) : Step

        data class Related(val videoId: String) : Step

        data class RelatedNext(val token: String) : Step
    }

    override var totalCount: Int? = totalCount
        private set

    private val seen = HashSet(queuedVideoIds)

    override val resumeToken: String?
        get() = step?.let { current ->
            buildJsonObject {
                when (current) {
                    is Step.Radio -> {
                        put("step", STEP_RADIO)
                        put("videoId", current.videoId)
                    }
                    is Step.Playlist -> {
                        put("step", STEP_PLAYLIST)
                        put("url", current.url)
                        put("videoId", current.videoId)
                        put("index", current.index)
                    }
                    is Step.Continue -> {
                        put("step", STEP_CONTINUE)
                        put("continuation", current.token)
                    }
                    is Step.Related -> {
                        put("step", STEP_RELATED)
                        put("videoId", current.videoId)
                    }
                    is Step.RelatedNext -> {
                        put("step", STEP_RELATED_NEXT)
                        put("continuation", current.token)
                    }
                }
                put("total", totalCount)
            }.toString()
        }

    override suspend fun loadMore(): QueueSource.Page {
        val current = step ?: return QueueSource.Page(emptyList(), hasMore = false)
        val page = try {
            fetch(current)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            log?.log(Logger.Level.WARN, "queue page failed", e)
            throw e
        }
        val related = current is Step.Related || current is Step.RelatedNext
        step = page.continuation?.let { if (related) Step.RelatedNext(it) else Step.Continue(it) }
        page.pageHeader?.itemCount?.let { totalCount = it }
        val items = page.sections.flatMap { it.items }
            .filter { it.kind == YtFeedItem.KIND_VIDEO && seen.add(it.id) }
            .map { it.toYtMedia() }
        return QueueSource.Page(items, hasMore = step != null)
    }

    private suspend fun fetch(current: Step): YtFeedPage = when (current) {
        is Step.Radio -> engines.startRadioQueue(current.videoId, log)
        is Step.Playlist -> engines.playlistQueue(current.url, current.videoId, current.index, log)
        is Step.Continue -> engines.queueContinuation(current.token, log)
        is Step.Related -> engines.watchNext(videoId = current.videoId, logger = log)
        is Step.RelatedNext -> engines.watchNext(continuation = current.token, logger = log)
    }

    companion object {
        private const val STEP_RADIO = "radio"
        private const val STEP_PLAYLIST = "playlist"
        private const val STEP_CONTINUE = "next"
        private const val STEP_RELATED = "related"
        private const val STEP_RELATED_NEXT = "relatedNext"

        /** [videoId]'s related videos, after the video itself (already queued). */
        fun related(engines: DynamicEngineManager, videoId: String, log: Logger?): QueueSource =
            NextQueueSource(engines, Step.Related(videoId), null, listOf(videoId), log)

        /** [videoId]'s radio, after the video itself (already queued). */
        fun radio(engines: DynamicEngineManager, videoId: String, log: Logger?): QueueSource =
            NextQueueSource(engines, Step.Radio(videoId), null, listOf(videoId), log)

        /** A playlist page's list past [loaded] (the page's videos, in order); null when nothing was loaded. */
        fun playlist(
            engines: DynamicEngineManager,
            url: String,
            loaded: List<YtFeedItem>,
            totalCount: Int?,
            log: Logger?,
        ): QueueSource? {
            val last = loaded.lastOrNull() ?: return null
            return NextQueueSource(engines, Step.Playlist(url, last.id, loaded.lastIndex), totalCount, loaded.map { it.id }, log)
        }

        /** The source a saved [QueueSource.resumeToken] describes, continuing past [queued]; null for a
         *  token this build can't read. */
        fun resume(token: String, engines: DynamicEngineManager, queued: List<PlayableItem>, log: Logger?): QueueSource? {
            val (step, totalCount) = try {
                val json = Json.parseToJsonElement(token) as JsonObject
                val step = when (json.string("step")) {
                    STEP_RADIO -> Step.Radio(json.string("videoId"))
                    STEP_PLAYLIST -> Step.Playlist(json.string("url"), json.string("videoId"), json.int("index"))
                    STEP_CONTINUE -> Step.Continue(json.string("continuation"))
                    STEP_RELATED -> Step.Related(json.string("videoId"))
                    STEP_RELATED_NEXT -> Step.RelatedNext(json.string("continuation"))
                    else -> return null
                }
                step to json.intOrNull("total")
            } catch (e: Exception) {
                log?.log(Logger.Level.WARN, "unreadable queue resume token", e)
                return null
            }
            val queuedIds = queued.mapNotNull { (it as? PlayableItem.YtMedia)?.videoId }
            return NextQueueSource(engines, step, totalCount, queuedIds, log)
        }
    }
}

/**
 * The queue source continuing this playlist page's list past [loaded]. Always given, whatever the
 * page's own paging reports: /next answers an empty page at the list's end.
 */
internal fun Pager.State.Ready?.queueSource(
    engines: DynamicEngineManager,
    url: String,
    loaded: List<YtFeedItem>,
    log: Logger?,
): QueueSource? = NextQueueSource.playlist(engines, url, loaded, this?.pageHeader?.itemCount, log?.fork("queue-source"))
