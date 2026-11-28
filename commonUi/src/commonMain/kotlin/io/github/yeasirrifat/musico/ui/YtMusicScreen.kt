package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeasirrifat.musico.dynamicengine.yt.YtFeedItem
import io.github.yeasirrifat.musico.dynamicengine.yt.extractMusicBrowse
import io.github.yeasirrifat.musico.dynamicengine.yt.extractMusicCharts
import io.github.yeasirrifat.musico.dynamicengine.yt.extractMusicExplore
import io.github.yeasirrifat.musico.dynamicengine.yt.extractMusicHome
import io.github.yeasirrifat.musico.dynamicengine.yt.extractMusicLibrary
import io.github.yeasirrifat.musico.dynamicengine.yt.extractMusicNewReleases
import io.github.yeasirrifat.musico.settings.AppSettings
import io.github.yeasirrifat.musico.settings.flow
import io.github.yeasirrifat.musico.settings.put
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.detail_playlist
import io.github.yeasirrifat.musico.ui.resources.play_all
import io.github.yeasirrifat.musico.ui.resources.shuffle_all
import io.github.yeasirrifat.musico.ui.resources.ytmusic_explore_empty
import io.github.yeasirrifat.musico.ui.resources.ytmusic_home_empty
import io.github.yeasirrifat.musico.ui.resources.ytmusic_library_empty
import io.github.yeasirrifat.musico.ui.resources.ytmusic_tab_charts
import io.github.yeasirrifat.musico.ui.resources.ytmusic_tab_explore
import io.github.yeasirrifat.musico.ui.resources.ytmusic_tab_home
import io.github.yeasirrifat.musico.ui.resources.ytmusic_tab_library
import io.github.yeasirrifat.musico.ui.resources.ytmusic_tab_new_releases
import kmpcommon.log.Logger
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The engine-composed music detail link prefix ("/ytmusic/browse?id=…", see musicParse.ts) — the
 *  app routes items/deeplinks carrying it to the music detail layer instead of the WEB pages. */
const val MusicBrowsePrefix = "/ytmusic/browse"

/** The YT Music top tabs. All but Library are anonymous WEB_REMIX feeds; Library needs sign-in. */
/** [key] is what a restart resumes by: fixed, shared with the Rust app, never renamed. */
enum class YtMusicTab(val key: String, val label: StringResource) {
    Home("home", Res.string.ytmusic_tab_home),
    Explore("explore", Res.string.ytmusic_tab_explore),
    NewReleases("new_releases", Res.string.ytmusic_tab_new_releases),
    Charts("charts", Res.string.ytmusic_tab_charts),
    Library("library", Res.string.ytmusic_tab_library),
}

/**
 * YT Music — the music.youtube.com surface. Swipeable tabs, each backed by a cached
 * [FeedSession] over the `ytmusic/…` engine commands and drawn with the shared [FeedList]. Library
 * is the signed-in `ytmusic/library` feed — the sign-in preface when logged out; its filter chips
 * (Playlists / Songs / Albums / …) and sort menu ride the page's own chip/sort rows. Songs play on
 * tap (FeedList's default); album/artist/playlist cards navigate through [onOpen] (an
 * engine-composed "/ytmusic/browse?…" link). The section's search lives in the shell app bar.
 *
 * [sessions] is hoisted from the app root (like Discover's) so switching tabs — or returning from a
 * search/detail layer — shows the loaded feed at its scroll position instead of reloading; it is
 * cleared when the content locale or login changes.
 */
@Composable
fun YtMusicScreen(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    sessions: MutableMap<YtMusicTab, FeedSession>,
    localeEpoch: Int,
    scope: CoroutineScope,
    signedIn: Boolean = false,
    onLogin: () -> Unit = {},
    onOpen: ((YtFeedItem) -> Unit)? = null,
    onDeeplink: ((link: String, title: String?) -> Unit)? = null,
) {
    val tabs = remember(graph) { YtMusicTab.entries.filter { !graph.guest || it != YtMusicTab.Library } }
    var tab by rememberSaveable {
        val saved = graph.settings.flow(AppSettings.lastYtMusicTab).value
        mutableStateOf(tabs.firstOrNull { it.key == saved } ?: YtMusicTab.Home)
    }
    LaunchedEffect(tab) { graph.settings.put(AppSettings.lastYtMusicTab, tab.key) }
    DisposableEffect(tabs) {
        val remove = GlobalShortcutActions.pushTabHandler { i ->
            tabs.getOrNull(i - 1)?.let { tab = it; true } ?: false
        }
        onDispose { remove() }
    }
    // Live swipe progress (−1..1) so the underline tracks the drag, not just the commit — same as
    // Discover / Library.
    var tabDrag by remember { mutableFloatStateOf(0f) }
    val openDrawer = LocalOpenNavDrawer.current
    Column(Modifier.fillMaxSize()) {
        // The tab row is pinned under the app bar and elevates with it (one continuous surface),
        // exactly like Library's — the shell app bar drops its own bottom shadow for this section.
        ElevatedBarColumn {
            YtMusicTabRow(tabs, tab) { tab = it }
        }
        SwipeTabSwitcher(
            tab,
            tabs,
            onSelect = { tab = it },
            onDragProgress = { tabDrag = it },
            leadingEdgeReserve = NavDrawerEdgeReserve,
            onLeadingEdgeSwipe = openDrawer,
        ) { current ->
            if (current == YtMusicTab.Library && !signedIn) {
                LoginPreface(onLogin)
            } else {
                val session = remember(current, localeEpoch) {
                    sessions.getOrPut(current) {
                        val log = graph.logger?.fork("YtMusic" + current.name)
                        FeedSession(
                            scope,
                            log,
                            reloadFetch = if (current == YtMusicTab.Home) {
                                { continuation -> graph.engines.extractMusicHome(continuation, log, refresh = true) }
                            } else {
                                null
                            },
                        ) { continuation ->
                            when (current) {
                                YtMusicTab.Explore -> graph.engines.extractMusicExplore(continuation, log)
                                YtMusicTab.NewReleases -> graph.engines.extractMusicNewReleases(continuation, log)
                                YtMusicTab.Charts -> graph.engines.extractMusicCharts(continuation, log)
                                YtMusicTab.Library -> graph.engines.extractMusicLibrary(continuation, log)
                                else -> graph.engines.extractMusicHome(continuation, log)
                            }
                        }.also { it.pager.refresh() }
                    }
                }
                FeedList(
                    session.pager,
                    coordinator,
                    emptyMessage = stringResource(
                        when (current) {
                            YtMusicTab.Explore -> Res.string.ytmusic_explore_empty
                            YtMusicTab.Library -> Res.string.ytmusic_library_empty
                            else -> Res.string.ytmusic_home_empty
                        },
                    ),
                    onOpen = onOpen,
                    listState = session.listState,
                    onDeeplink = onDeeplink,
                    musicShelves = current != YtMusicTab.Library,
                )
            }
        }
    }
}

/**
 * The music tabs as YouTube Music's chip strip: a soft red-tinted wash fading into the ground, then
 * a scrolling row of chips. The selected chip inverts (white on dark, black on light) and the row
 * keeps it in view as swipes change the tab.
 */
@Composable
private fun YtMusicTabRow(tabs: List<YtMusicTab>, selected: YtMusicTab, onSelect: (YtMusicTab) -> Unit) {
    val ground = DesignColors.Surface
    val wash = lerp(ground, DesignColors.Accent, if (DesignColors.isDark) 0.16f else 0.07f)
    val listState = rememberLazyListState()
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
    LaunchedEffect(selectedIndex) { listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0)) }
    Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(wash, ground)))) {
        LazyRow(
            Modifier.fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = DesignSpacing.MarginCompact, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(DesignSpacing.Space8),
        ) {
            itemsIndexed(tabs, key = { _, t -> t.key }) { _, t ->
                MusicChip(stringResource(t.label), t == selected) { onSelect(t) }
            }
        }
    }
}

/** A music chip: translucent on the ground, inverted when selected, colors gliding between the two. */
@Composable
private fun MusicChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val glide = MusicoMotion.move<Color>(MusicoMotion.Quick)
    val idle = if (DesignColors.isDark) Color(0x1FFFFFFF) else Color(0x0F000000)
    val fill by animateColorAsState(if (selected) DesignColors.InkStrong else idle, glide, label = "musicChipFill")
    val ink by animateColorAsState(if (selected) DesignColors.OnInk else DesignColors.Ink, glide, label = "musicChipInk")
    val shape = RoundedCornerShape(8.dp)
    ChipTapArea(onClick, selected = selected) { indication ->
        Text(
            label,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ink),
            maxLines = 1,
            modifier = Modifier.clip(shape).background(fill).then(indication).chipPadding(),
        )
    }
}

/**
 * A music detail page (album / artist / playlist) served by `ytmusic/browse`. [url] is the
 * engine-composed "/ytmusic/browse?id=<browseId>" link, round-tripped VERBATIM; [item] seeds the
 * header while it loads.
 */
class MusicBrowseSession(
    graph: AppGraph,
    scope: CoroutineScope,
    val url: String,
    val item: YtFeedItem,
    parentLog: Logger?,
) {
    internal val log = parentLog?.fork("MusicBrowse", mapOf("url" to url))
    val feed = FeedSession(scope, log) { continuation ->
        graph.engines.extractMusicBrowse(url, continuation = continuation, logger = log)
    }

    init {
        feed.pager.refresh()
    }

    fun close() {
        feed.close()
    }
}

/**
 * The music detail surface served by `ytmusic/browse`, in one of two shapes:
 * - an **album / playlist** reads like the WEB [PlaylistDetailScreen] — "Playlist" · a [PlaylistHeader]
 *   (title · meta · actions · shuffle FAB), and a song tap plays the page as the queue;
 * - a **category feed** (Explore's New releases / Charts / Moods & genres / a mood category, browseId
 *   `FEmusic_…`) is just its title over the shelves — no track-list header or shuffle, since it's a
 *   feed of collections, not a track list.
 * (Artists reuse [ChannelDetailScreen] instead — routed in App.kt.)
 */
@Composable
fun MusicDetailScreen(
    coordinator: PlaybackCoordinator,
    session: MusicBrowseSession,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onOpen: ((YtFeedItem) -> Unit)? = null,
    onDeeplink: ((link: String, title: String?) -> Unit)? = null,
    onDownload: ((title: String, pager: Pager) -> Unit)? = null,
) {
    val state by session.feed.pager.state.collectAsStateWithLifecycle()
    val ready = state as? Pager.State.Ready
    val videos = ready?.sections.orEmpty().flatMap { it.items }.filter { it.kind == YtFeedItem.KIND_VIDEO }
    // A category/feed browse (New releases, Charts, Moods & genres, a mood) vs a track list.
    val isFeed = session.url.contains("id=FEmusic")

    val store = coordinator.graph.mediaStore
    var creatingLocal by remember { mutableStateOf<String?>(null) }
    if (store != null) {
        creatingLocal?.let { title -> LocalPlaylistFromDownloadsDialog(store, title, session.feed.pager) { creatingLocal = null } }
    }

    Column(Modifier.fillMaxSize()) {
        DetailAppBar(
            if (isFeed) (ready?.pageHeader?.title ?: session.item.title) else stringResource(Res.string.detail_playlist),
            onBack,
            onSearch,
        )
        FeedList(
            session.feed.pager,
            coordinator,
            onPlayItem = if (isFeed) {
                null
            } else {
                { tapped ->
                    coordinator.playAll(
                        videos,
                        startIndex = videos.indexOfFirst { it.id == tapped.id }.coerceAtLeast(0),
                        source = ready.queueSource(coordinator.graph.engines, session.url, videos, session.log),
                    )
                }
            },
            topContent = if (isFeed) {
                if (videos.isEmpty()) {
                    null
                } else {
                    {
                        PlayAllBar(
                            onPlayAll = { coordinator.playAll(videos, shuffle = false) },
                            onShuffleAll = { coordinator.playAll(videos, startIndex = videos.indices.random(), shuffle = true) },
                        )
                    }
                }
            } else {
                {
                    val title = ready?.pageHeader?.title ?: session.item.title
                    PlaylistHeader(
                        title = title,
                        meta = ready?.pageHeader?.subtitleLine1 ?: session.item.subtitleLine1,
                        onShare = sharePlaylist(session.item, ready?.pageHeader),
                        onShuffle = if (videos.isEmpty()) {
                            null
                        } else {
                            {
                                coordinator.playAll(
                                    videos,
                                    startIndex = videos.indices.random(),
                                    shuffle = true,
                                    source = ready.queueSource(coordinator.graph.engines, session.url, videos, session.log),
                                )
                            }
                        },
                        onDownload = onDownload?.let { open -> { open(title, session.feed.pager) } },
                        onCreateLocal = store?.let { { creatingLocal = title } },
                    )
                }
            },
            onOpen = onOpen,
            listState = session.feed.listState,
            onDeeplink = onDeeplink,
        )
    }
}

@Composable
internal fun PlayAllBar(onPlayAll: () -> Unit, onShuffleAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.Space16, vertical = DesignSpacing.Space8),
        horizontalArrangement = Arrangement.spacedBy(DesignSpacing.Space8),
    ) {
        PlayPill(Icons.Default.PlayArrow, stringResource(Res.string.play_all), filled = true, onClick = onPlayAll)
        PlayPill(Icons.Default.Shuffle, stringResource(Res.string.shuffle_all), filled = false, onClick = onShuffleAll)
    }
}

/** YouTube Music's action pill: a solid white (ink) Play, or an outlined Shuffle. */
@Composable
internal fun PlayPill(icon: ImageVector, label: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val content = if (filled) DesignColors.OnInk else DesignColors.Ink
    Row(
        modifier
            .height(40.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(DesignColors.InkStrong) else Modifier.border(1.dp, DesignColors.OutlineSoft, shape))
            .bounceClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(DesignSpacing.Space8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = content)
        Text(
            label,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = content),
        )
    }
}
