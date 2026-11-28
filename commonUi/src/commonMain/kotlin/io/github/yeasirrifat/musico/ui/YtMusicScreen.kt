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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import io.github.yeasirrifat.musico.ui.resources.cd_menu
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.yeasirrifat.musico.ui.resources.cd_search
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
    tab: YtMusicTab,
    onTab: (YtMusicTab) -> Unit,
    signedIn: Boolean = false,
    onLogin: () -> Unit = {},
    onOpen: ((YtFeedItem) -> Unit)? = null,
    onDeeplink: ((link: String, title: String?) -> Unit)? = null,
) {
    // Home and Library: the bottom bar's two pages (Search is its own layer). [tab] is hoisted to the shell,
    // which owns the bar.
    val tabs = remember(graph) { YtMusicTab.entries.filter { it == YtMusicTab.Home || (it == YtMusicTab.Library && !graph.guest) } }
    LaunchedEffect(tab) { graph.settings.put(AppSettings.lastYtMusicTab, tab.key) }
    DisposableEffect(tabs) {
        val remove = GlobalShortcutActions.pushTabHandler { i ->
            tabs.getOrNull(i - 1)?.let { onTab(it); true } ?: false
        }
        onDispose { remove() }
    }
    // Live swipe progress (−1..1) so the underline tracks the drag, not just the commit — same as
    // Discover / Library.
    var tabDrag by remember { mutableFloatStateOf(0f) }
    val openDrawer = LocalOpenNavDrawer.current
    Column(Modifier.fillMaxSize()) {
        SwipeTabSwitcher(
            tab,
            tabs,
            onSelect = onTab,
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


/**
 * YouTube Music's home header: the logo and "Music" wordmark, then the bell and the account photo. It sits
 * bare over the shell's tinted top gradient (no bar surface of its own).
 */
@Composable
internal fun YtMusicAppBar(
    account: io.github.yeasirrifat.musico.dynamicengine.yt.YtAccountInfo?,
    onProfile: () -> Unit,
    /** Opens the navigation drawer; null (rail layouts) shows no menu button. */
    onMenu: (() -> Unit)? = null,
) {
    AppBarRow {
        if (onMenu != null) {
            ActionIcon(Icons.Default.Menu, stringResource(Res.string.cd_menu), tint = DesignColors.InkStrong, onClick = onMenu)
        } else {
            Spacer(Modifier.width(4.dp))
        }
        Icon(YoutubeMusicBrandIcon, null, Modifier.size(32.dp), tint = Color.Unspecified)
        Text(
            "Music",
            style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, color = DesignColors.InkStrong),
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onProfile),
            contentAlignment = Alignment.Center,
        ) {
            val thumbs = account?.thumbs.orEmpty()
            if (thumbs.isNotEmpty()) {
                ThumbImage(thumbs, CircleShape) { ThumbPlaceholder(Icons.Outlined.Person, 16.dp) }
            } else {
                Box(Modifier.matchParentSize().background(DesignColors.Placeholder), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, null, Modifier.size(18.dp), tint = DesignColors.InkMuted)
                }
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}

/** YouTube Music's bottom bar: Home · Search · Library, icon over label; the current page is filled and bold. */
@Composable
internal fun YtMusicBottomBar(
    tab: YtMusicTab,
    showLibrary: Boolean,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().background(DesignColors.Surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomBarItem(Icons.Filled.Home, Icons.Outlined.Home, stringResource(Res.string.ytmusic_tab_home), tab == YtMusicTab.Home, onHome)
        BottomBarItem(Icons.Outlined.Search, Icons.Outlined.Search, stringResource(Res.string.cd_search), false, onSearch)
        if (showLibrary) {
            BottomBarItem(Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, stringResource(Res.string.ytmusic_tab_library), tab == YtMusicTab.Library, onLibrary)
        }
    }
}

@Composable
private fun RowScope.BottomBarItem(
    selectedIcon: ImageVector,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // Every size here is fixed, whatever is selected: the filled and outline glyphs, and the bold and regular
    // label (different font files, so different line metrics), must not nudge the icon when the page changes.
    val tint by animateColorAsState(if (selected) DesignColors.InkStrong else DesignColors.InkMuted, label = "navTint")
    Column(
        Modifier
            .weight(1f)
            .height(56.dp)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // One Icon, swapped in place: a Crossfade/AnimatedContent re-measures and re-places the glyph while the
        // two states overlap, which read as the icon hopping when the page changed. The tint still animates.
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            Icon(if (selected) selectedIcon else icon, null, Modifier.size(28.dp), tint = tint)
        }
        Box(Modifier.height(16.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = tint,
                ),
                maxLines = 1,
            )
        }
    }
}
