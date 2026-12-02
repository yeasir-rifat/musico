package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeasirrifat.musico.dynamicengine.yt.YtLocaleOption
import io.github.yeasirrifat.musico.dynamicengine.yt.YtLocales
import io.github.yeasirrifat.musico.dynamicengine.yt.applyYtLocale
import io.github.yeasirrifat.musico.dynamicengine.yt.ytLocaleOptions
import io.github.yeasirrifat.musico.settings.AppSettings
import io.github.yeasirrifat.musico.settings.BoolSetting
import io.github.yeasirrifat.musico.settings.flow
import io.github.yeasirrifat.musico.settings.put
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.cd_back
import io.github.yeasirrifat.musico.ui.resources.cd_search
import io.github.yeasirrifat.musico.ui.resources.dialog_cancel
import io.github.yeasirrifat.musico.ui.resources.ic_sponsor_block
import io.github.yeasirrifat.musico.ui.resources.section_settings
import io.github.yeasirrifat.musico.ui.resources.settings_advanced
import io.github.yeasirrifat.musico.ui.resources.settings_audio_focus
import io.github.yeasirrifat.musico.ui.resources.settings_audio_focus_apps
import io.github.yeasirrifat.musico.ui.resources.settings_audio_focus_calls
import io.github.yeasirrifat.musico.ui.resources.settings_auto_update
import io.github.yeasirrifat.musico.ui.resources.settings_auto_update_hint
import io.github.yeasirrifat.musico.ui.resources.settings_cache_empty
import io.github.yeasirrifat.musico.ui.resources.settings_caption_style
import io.github.yeasirrifat.musico.ui.resources.settings_changelog
import io.github.yeasirrifat.musico.ui.resources.settings_clear_cache
import io.github.yeasirrifat.musico.ui.resources.settings_clear_cache_confirm
import io.github.yeasirrifat.musico.ui.resources.settings_clear_cache_message
import io.github.yeasirrifat.musico.ui.resources.settings_clear_cache_title
import io.github.yeasirrifat.musico.ui.resources.settings_content_locale_hint
import io.github.yeasirrifat.musico.ui.resources.settings_content_region
import io.github.yeasirrifat.musico.ui.resources.settings_crash_reports
import io.github.yeasirrifat.musico.ui.resources.settings_crash_reports_hint
import io.github.yeasirrifat.musico.ui.resources.settings_debug
import io.github.yeasirrifat.musico.ui.resources.settings_enable_pip
import io.github.yeasirrifat.musico.ui.resources.settings_enable_pip_hint
import io.github.yeasirrifat.musico.ui.resources.settings_eq_hint
import io.github.yeasirrifat.musico.ui.resources.settings_language
import io.github.yeasirrifat.musico.ui.resources.settings_licenses
import io.github.yeasirrifat.musico.ui.resources.settings_licenses_intro
import io.github.yeasirrifat.musico.ui.resources.settings_player_cache
import io.github.yeasirrifat.musico.ui.resources.settings_search_empty
import io.github.yeasirrifat.musico.ui.resources.settings_search_placeholder
import io.github.yeasirrifat.musico.ui.resources.settings_section_about
import io.github.yeasirrifat.musico.ui.resources.settings_section_appearance
import io.github.yeasirrifat.musico.ui.resources.settings_section_content
import io.github.yeasirrifat.musico.ui.resources.settings_section_devices
import io.github.yeasirrifat.musico.ui.resources.settings_section_downloads
import io.github.yeasirrifat.musico.ui.resources.settings_section_playback
import io.github.yeasirrifat.musico.ui.resources.settings_section_privacy
import io.github.yeasirrifat.musico.ui.resources.settings_show_fps
import io.github.yeasirrifat.musico.ui.resources.settings_show_fps_hint
import io.github.yeasirrifat.musico.ui.resources.settings_source_code
import io.github.yeasirrifat.musico.ui.resources.settings_speed_hint
import io.github.yeasirrifat.musico.ui.resources.settings_sponsor_block
import io.github.yeasirrifat.musico.ui.resources.settings_sponsor_block_hint
import io.github.yeasirrifat.musico.ui.resources.settings_stable_volume
import io.github.yeasirrifat.musico.ui.resources.settings_stable_volume_hint
import io.github.yeasirrifat.musico.ui.resources.settings_stats
import io.github.yeasirrifat.musico.ui.resources.settings_stats_hint
import io.github.yeasirrifat.musico.ui.resources.settings_terms
import io.github.yeasirrifat.musico.ui.resources.settings_theme
import io.github.yeasirrifat.musico.ui.resources.settings_theme_amoled
import io.github.yeasirrifat.musico.ui.resources.settings_theme_dark
import io.github.yeasirrifat.musico.ui.resources.settings_theme_light
import io.github.yeasirrifat.musico.ui.resources.settings_theme_system
import io.github.yeasirrifat.musico.ui.resources.settings_value_off
import io.github.yeasirrifat.musico.ui.resources.settings_value_on
import io.github.yeasirrifat.musico.ui.resources.settings_versions
import io.github.yeasirrifat.musico.ui.resources.settings_versions_app
import io.github.yeasirrifat.musico.ui.resources.settings_versions_engine
import io.github.yeasirrifat.musico.ui.resources.settings_versions_player
import io.github.yeasirrifat.musico.ui.resources.sound_eq
import io.github.yeasirrifat.musico.ui.resources.sound_speed
import kmpcommon.log.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import projectcommon.error.runSuspendCatching
import projectcommon.log.captureUnlessEnvironmental

internal enum class SettingsPage { Main, Advanced, SponsorBlock }

/** A Settings row (or opaque block of rows) that can be listed on a page and found by the search. */
private class SettingsEntry(
    val page: SettingsPage,
    val group: Int,
    val section: String,
    val title: String,
    val keywords: String,
    val underIcon: Boolean,
    val showHeader: Boolean,
    val content: @Composable ColumnScope.() -> Unit,
) {
    fun matches(query: String) =
        title.contains(query, ignoreCase = true) || keywords.contains(query, ignoreCase = true) || section.contains(query, ignoreCase = true)
}

@Composable
fun SettingsScreen(graph: AppGraph, signedIn: Boolean = false, onLogin: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val uiLanguage by remember(graph) { graph.settings.flow(AppSettings.uiLanguage) }.collectAsStateWithLifecycle()
    val theme by remember(graph) { graph.settings.flow(AppSettings.theme) }.collectAsStateWithLifecycle()
    // The content locale LIVES in the engine; this screen has exactly two jobs: ask the engine for
    // the region menu + the current pick (one call, when the screen opens and again after a pick),
    // and report picks with applyYtLocale. There is ONE language: the app language doubles as the
    // content language (hl, resolved from the picker's supported list), so only the region has its
    // own YouTube-served picker. Until the reply lands (or if it fails) the region row still shows
    // Automatic; it just can't offer alternatives yet.
    var options by remember { mutableStateOf(YtLocales()) }
    var loadingOptions by remember { mutableStateOf(true) }
    var localeRevision by remember { mutableStateOf(0) }
    LaunchedEffect(graph.engines, localeRevision) {
        loadingOptions = true
        runSuspendCatching { graph.engines.ytLocaleOptions() }
            .onSuccess { options = it }
            .onFailure { graph.logger?.fork("settings")?.log(Logger.Level.WARN, "locale options fetch failed", it) }
        loadingOptions = false
    }
    suspend fun applyLocale(gl: String?) {
        runSuspendCatching { graph.engines.applyYtLocale(gl) }
            .onFailure { graph.logger?.fork("settings")?.captureUnlessEnvironmental(it, "applyYtLocale failed — UI reloads as if it changed") }
        localeRevision++ // re-ask: the labels and the automatic answer follow the new locale
        graph.localeEpoch.value++ // locale-shaped caches (Discover feeds) refetch
    }
    fun pickLocale(gl: String) {
        scope.launch { applyLocale(gl) }
    }
    val config by remember(graph) { graph.remoteConfig ?: emptyFlow() }.collectAsStateWithLifecycle(initialValue = null)

    var page by remember { mutableStateOf(SettingsPage.Main) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(TextFieldValue()) }
    fun open(target: SettingsPage) {
        page = target
        searching = false
        query = TextFieldValue()
    }
    val navigateToSection = LocalNavigateToSection.current
    val leave: () -> Unit = {
        when {
            searching -> {
                searching = false
                query = TextFieldValue()
            }
            page != SettingsPage.Main -> page = SettingsPage.Main
            else -> navigateToSection(AppSection.Discover)
        }
    }
    NestedBackHandler(enabled = searching || page != SettingsPage.Main, onBack = leave)

    val title = stringResource(
        when (page) {
            SettingsPage.Main -> Res.string.section_settings
            SettingsPage.Advanced -> Res.string.settings_advanced
            SettingsPage.SponsorBlock -> Res.string.settings_sponsor_block
        },
    )
    val searchLabel = stringResource(Res.string.cd_search)
    val backLabel = stringResource(Res.string.cd_back)
    val searchPlaceholder = stringResource(Res.string.settings_search_placeholder)
    ReplaceAppBar(enabled = true) {
        if (searching) {
            SearchInputBar(
                value = query,
                onValue = { query = it },
                onSubmit = {},
                onBack = leave,
                placeholder = searchPlaceholder,
            )
        } else {
            ElevatedBarColumn {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsBarButton(Icons.AutoMirrored.Filled.ArrowBack, backLabel, leave)
                    Text(
                        title,
                        style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = DesignColors.Ink),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    SettingsBarButton(Icons.Filled.Search, searchLabel) { searching = true }
                }
            }
        }
    }

    val sAppearance = stringResource(Res.string.settings_section_appearance)
    val sContent = stringResource(Res.string.settings_section_content)
    val sPlayback = stringResource(Res.string.settings_section_playback)
    val sAdvanced = stringResource(Res.string.settings_advanced)
    val sDownloads = stringResource(Res.string.settings_section_downloads)
    val sDevices = stringResource(Res.string.settings_section_devices)
    val sPrivacy = stringResource(Res.string.settings_section_privacy)
    val sAbout = stringResource(Res.string.settings_section_about)
    val sDebug = stringResource(Res.string.settings_debug)

    val entries = mutableListOf<SettingsEntry>()
    fun entry(
        at: SettingsPage,
        group: Int,
        section: String,
        label: String,
        keywords: String = "",
        underIcon: Boolean = false,
        showHeader: Boolean = false,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        entries += SettingsEntry(at, group, section, label, keywords, underIcon, showHeader, content)
    }

    entry(SettingsPage.Main, 0, sAppearance, stringResource(Res.string.settings_theme), underIcon = true, showHeader = true) {
        ThemeRow(
            current = theme,
            onSelect = { value -> scope.launch { graph.settings.put(AppSettings.theme, value) } },
        )
    }
    entry(SettingsPage.Main, 0, sAppearance, stringResource(Res.string.settings_language), underIcon = true, showHeader = true) {
        LanguageRow(
            current = uiLanguage.ifBlank { defaultUiLanguageTag() },
            onSelect = { tag ->
                scope.launch {
                    // The put rebuilds the app under key(tag), cancelling this screen's scope —
                    // the engine notify must outlive it.
                    withContext(NonCancellable) {
                        // Persist FIRST: apply is only the notify — the engine re-pulls this setting.
                        graph.settings.put(AppSettings.uiLanguage, tag)
                        applyLocale(gl = null)
                    }
                }
            },
        )
    }
    entry(
        SettingsPage.Main,
        1,
        sContent,
        stringResource(Res.string.settings_content_region),
        keywords = stringResource(Res.string.settings_content_locale_hint),
        underIcon = true,
        showHeader = true,
    ) {
        ContentLocaleRow(
            title = stringResource(Res.string.settings_content_region),
            current = options.gl,
            options = options.regions,
            loading = loadingOptions,
            onSelect = { code -> pickLocale(gl = code) },
        )
    }
    entry(
        SettingsPage.Main,
        2,
        sPlayback,
        stringResource(Res.string.sound_speed),
        keywords = stringResource(Res.string.settings_speed_hint),
        underIcon = true,
        showHeader = true,
    ) { SpeedRow(graph) }
    entry(
        SettingsPage.Main,
        2,
        sPlayback,
        stringResource(Res.string.sound_eq),
        keywords = stringResource(Res.string.settings_eq_hint),
        underIcon = true,
        showHeader = true,
    ) { EqualizerRow(graph) }
    entry(
        SettingsPage.Main,
        2,
        sPlayback,
        stringResource(Res.string.settings_enable_pip),
        keywords = stringResource(Res.string.settings_enable_pip_hint),
        underIcon = true,
        showHeader = true,
    ) {
        ToggleRow(
            graph,
            AppSettings.enablePip,
            Res.string.settings_enable_pip,
            Res.string.settings_enable_pip_hint,
            icon = rememberVectorPainter(Icons.Outlined.Videocam),
        )
    }
    entry(SettingsPage.Main, 2, sPlayback, stringResource(Res.string.settings_caption_style), underIcon = true, showHeader = true) { CaptionStyleRow(graph) }
    if (graph.audioFocusSetting) {
        entry(SettingsPage.Main, 3, sPlayback, stringResource(Res.string.settings_audio_focus), underIcon = true) { AudioFocusRow(graph) }
    }
    entry(
        SettingsPage.Main,
        3,
        sPlayback,
        stringResource(Res.string.settings_sponsor_block),
        keywords = stringResource(Res.string.settings_sponsor_block_hint),
        underIcon = true,
    ) { SponsorBlockRow(graph, onOpen = { open(SettingsPage.SponsorBlock) }) }
    entry(SettingsPage.Main, 4, sAdvanced, sAdvanced, underIcon = true) {
        SettingsItem(
            title = sAdvanced,
            icon = rememberVectorPainter(Icons.Outlined.Settings),
            chevron = true,
            onClick = { open(SettingsPage.Advanced) },
        )
    }
    if (graph.playerCache != null) {
        entry(SettingsPage.Main, 4, sAdvanced, stringResource(Res.string.settings_clear_cache), underIcon = true) { ClearCacheRow(graph) }
    }

    entry(
        SettingsPage.Advanced,
        10,
        sPlayback,
        stringResource(Res.string.settings_stable_volume),
        keywords = stringResource(Res.string.settings_stable_volume_hint),
        showHeader = true,
    ) {
        ToggleRow(
            graph,
            AppSettings.stableVolume,
            Res.string.settings_stable_volume,
            Res.string.settings_stable_volume_hint,
            showHint = true,
        )
    }
    if (graph.playerCache != null) {
        entry(SettingsPage.Advanced, 10, sPlayback, stringResource(Res.string.settings_player_cache), showHeader = true) {
            PlayerCacheRow(graph)
        }
    }
    if (graph.downloads != null) {
        entry(SettingsPage.Advanced, 11, sDownloads, sDownloads, showHeader = true) { DownloadSettingsRows(graph) }
    }
    if (graph.exportSessionCookies != null && graph.scanQrCode != null &&
        graph.confirmDeviceOwner != null && graph.api != null
    ) {
        entry(SettingsPage.Advanced, 12, sDevices, sDevices, showHeader = true) {
            LinkDevicesRow(graph, signedIn = signedIn, onLogin = onLogin)
        }
    }
    // Both telemetry consents are LIVE: the shells mirror them into the send-gates, so nothing
    // leaves the app while a switch is off, and no restart is needed either way.
    entry(
        SettingsPage.Advanced,
        13,
        sPrivacy,
        stringResource(Res.string.settings_crash_reports),
        keywords = stringResource(Res.string.settings_crash_reports_hint),
        showHeader = true,
    ) {
        ToggleRow(graph, AppSettings.crashReports, Res.string.settings_crash_reports, Res.string.settings_crash_reports_hint, showHint = true)
    }
    entry(
        SettingsPage.Advanced,
        13,
        sPrivacy,
        stringResource(Res.string.settings_stats),
        keywords = stringResource(Res.string.settings_stats_hint),
        showHeader = true,
    ) {
        ToggleRow(graph, AppSettings.stats, Res.string.settings_stats, Res.string.settings_stats_hint, showHint = true)
    }
    entry(SettingsPage.Advanced, 14, sAbout, stringResource(Res.string.settings_versions), showHeader = true) { VersionsRow(graph) }
    // Download updates in the background (on by default); installing still waits for a tap.
    if (graph.updates != null) {
        entry(
            SettingsPage.Advanced,
            14,
            sAbout,
            stringResource(Res.string.settings_auto_update),
            keywords = stringResource(Res.string.settings_auto_update_hint),
            showHeader = true,
        ) {
            ToggleRow(graph, AppSettings.autoDownloadUpdates, Res.string.settings_auto_update, Res.string.settings_auto_update_hint, showHint = true)
        }
    }
    val links = AppLinks(config)
    config?.features?.changelogUrl?.let { url ->
        entry(SettingsPage.Advanced, 14, sAbout, stringResource(Res.string.settings_changelog), showHeader = true) {
            LinkRow(Res.string.settings_changelog, url)
        }
    }
    entry(SettingsPage.Advanced, 14, sAbout, stringResource(Res.string.settings_source_code), showHeader = true) {
        LinkRow(Res.string.settings_source_code, links.sourceCode)
    }
    entry(SettingsPage.Advanced, 14, sAbout, stringResource(Res.string.settings_terms), showHeader = true) {
        LinkRow(Res.string.settings_terms, links.terms)
    }
    entry(SettingsPage.Advanced, 14, sAbout, stringResource(Res.string.settings_licenses), showHeader = true) { LicensesRow() }
    entry(
        SettingsPage.Advanced,
        15,
        sDebug,
        stringResource(Res.string.settings_show_fps),
        keywords = stringResource(Res.string.settings_show_fps_hint),
        showHeader = true,
    ) {
        ToggleRow(graph, AppSettings.showFps, Res.string.settings_show_fps, Res.string.settings_show_fps_hint, showHint = true)
    }

    // Report scroll to the shell so the app bar lifts once the content scrolls under it (every other
    // scrolling screen does this via TrackScroll; without it the bar never elevates).
    val scrollState = rememberScrollState()
    TrackScroll { scrollState.canScrollBackward }
    LaunchedEffect(page, searching) { scrollState.scrollTo(0) }
    AmbientGlassBackdrop {
        Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(top = LocalTopBarInset.current, bottom = DesignSpacing.SettingsSectionGap + LocalMiniPlayerInset.current)) {
            when {
                searching -> SearchResults(entries, query.text.trim())
                page == SettingsPage.SponsorBlock -> {
                    SettingsGap()
                    SettingsCard {
                        ToggleRow(
                            graph,
                            AppSettings.sponsorBlockEnabled,
                            Res.string.settings_sponsor_block,
                            Res.string.settings_sponsor_block_hint,
                            icon = painterResource(Res.drawable.ic_sponsor_block),
                            showHint = true,
                        )
                    }
                }
                else -> PageGroups(entries.filter { it.page == page })
            }
        }
    }
}

@Composable
private fun PageGroups(entries: List<SettingsEntry>) {
    entries.groupBy { it.group }.values.forEach { rows ->
        if (rows.first().showHeader) SettingsHeader(rows.first().section) else SettingsGap()
        SettingsCard {
            rows.forEachIndexed { index, row ->
                if (index > 0) SettingsDivider(underIcon = row.underIcon)
                row.content(this)
            }
        }
    }
}

@Composable
private fun SearchResults(entries: List<SettingsEntry>, query: String) {
    val hits = if (query.isEmpty()) entries else entries.filter { it.matches(query) }
    if (hits.isEmpty()) {
        Text(
            stringResource(Res.string.settings_search_empty),
            style = TextStyle(fontSize = 15.sp, color = DesignColors.InkSecondary, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        )
        return
    }
    hits.groupBy { it.section }.forEach { (section, rows) ->
        SettingsHeader(section)
        SettingsCard {
            rows.forEachIndexed { index, row ->
                if (index > 0) SettingsDivider(underIcon = row.underIcon)
                row.content(this)
            }
        }
    }
}

@Composable
private fun SpeedRow(graph: AppGraph) {
    var open by remember { mutableStateOf(false) }
    val config by graph.player.config.collectAsStateWithLifecycle()
    SettingsItem(
        title = stringResource(Res.string.sound_speed),
        icon = rememberVectorPainter(Icons.Outlined.Speed),
        value = speedLabel(config.speed),
        chevron = true,
        onClick = { open = true },
    )
    if (open) PlaybackFxSheet(graph.player, onDismiss = { open = false })
}

private fun speedLabel(speed: Float): String {
    val text = trimFloat(speed)
    return (if ('.' in text) text else "$text.0") + "x"
}

@Composable
private fun EqualizerRow(graph: AppGraph) {
    var open by remember { mutableStateOf(false) }
    SettingsItem(
        title = stringResource(Res.string.sound_eq),
        icon = rememberVectorPainter(Icons.Outlined.Equalizer),
        chevron = true,
        onClick = { open = true },
    )
    if (open) EqualizerFxSheet(graph, onDismiss = { open = false })
}

/** A boolean setting as a switch row: tap anywhere to flip, persisted immediately. */
@Composable
internal fun ToggleRow(
    graph: AppGraph,
    setting: BoolSetting,
    title: StringResource,
    hint: StringResource,
    icon: Painter? = null,
    showHint: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val enabled by remember(graph, setting) { graph.settings.flow(setting) }.collectAsStateWithLifecycle()
    SettingsItem(
        title = stringResource(title),
        modifier = Modifier.toggleable(value = enabled, role = Role.Switch) { scope.launch { graph.settings.put(setting, it) } },
        icon = icon,
        subtitle = if (showHint) stringResource(hint) else null,
        trailing = { CompactSwitch(enabled) },
    )
}

@Composable
private fun SponsorBlockRow(graph: AppGraph, onOpen: () -> Unit) {
    val enabled by remember(graph) { graph.settings.flow(AppSettings.sponsorBlockEnabled) }.collectAsStateWithLifecycle()
    SettingsItem(
        title = stringResource(Res.string.settings_sponsor_block),
        icon = painterResource(Res.drawable.ic_sponsor_block),
        value = stringResource(if (enabled) Res.string.settings_value_on else Res.string.settings_value_off),
        chevron = true,
        onClick = onOpen,
    )
}

private val AudioFocusOptions: List<Pair<String, StringResource>> = listOf(
    AppSettings.AUDIO_FOCUS_APPS to Res.string.settings_audio_focus_apps,
    AppSettings.AUDIO_FOCUS_CALLS to Res.string.settings_audio_focus_calls,
)

@Composable
private fun AudioFocusRow(graph: AppGraph) {
    val scope = rememberCoroutineScope()
    val current by remember(graph) { graph.settings.flow(AppSettings.audioFocus) }.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    val title = stringResource(Res.string.settings_audio_focus)
    val selected = (AudioFocusOptions.firstOrNull { it.first == current } ?: AudioFocusOptions.first()).first
    val entries = AudioFocusOptions.map { (value, label) -> YtLocaleOption(value, stringResource(label)) }
    SettingsItem(
        title = title,
        icon = rememberVectorPainter(Icons.Outlined.VolumeUp),
        subtitle = entries.first { it.code == selected }.label,
        chevron = true,
        onClick = { open = true },
    )
    if (open) {
        LocalePickerDialog(
            title = title,
            entries = entries,
            current = selected,
            loading = false,
            onSelect = { value ->
                open = false
                scope.launch { graph.settings.put(AppSettings.audioFocus, value) }
            },
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun ClearCacheRow(graph: AppGraph) {
    val cache = graph.playerCache ?: return
    val scope = rememberCoroutineScope()
    var used by remember { mutableStateOf(0L) }
    var revision by remember { mutableStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(cache, revision) { used = withContext(Dispatchers.IO) { cache.blobs.totalSize() } }
    SettingsItem(
        title = stringResource(Res.string.settings_clear_cache),
        icon = rememberVectorPainter(Icons.Outlined.Delete),
        value = if (used > 0) cacheSizeLabel(used) else stringResource(Res.string.settings_cache_empty),
        chevron = used > 0,
        onClick = if (used > 0) ({ confirm = true }) else null,
    )
    if (confirm) {
        val message = stringResource(Res.string.settings_clear_cache_message, cacheSizeLabel(used))
        ElevatedBarDialog(
            title = stringResource(Res.string.settings_clear_cache_title),
            onDismiss = { confirm = false },
            canScrollBackward = false,
            canScrollForward = false,
            buttons = {
                DialogSecondaryButton(stringResource(Res.string.dialog_cancel)) { confirm = false }
                TextButton(
                    onClick = {
                        confirm = false
                        scope.launch {
                            runSuspendCatching {
                                withContext(Dispatchers.IO) {
                                    val budget = cache.blobs.maxSize
                                    try {
                                        cache.blobs.setMaxSize(0)
                                    } finally {
                                        cache.blobs.setMaxSize(budget)
                                    }
                                    cache.index.cleanup(cache.blobs.keys())
                                }
                            }.onFailure { graph.logger?.fork("settings")?.captureUnlessEnvironmental(it, "clear player cache failed") }
                            revision++
                        }
                    },
                ) { Text(stringResource(Res.string.settings_clear_cache_confirm), color = DesignColors.Accent) }
            },
        ) {
            Text(
                message,
                Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.Space24, vertical = DesignSpacing.Space16),
                style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink, lineHeight = 20.sp),
            )
        }
    }
}

@Composable
private fun LinkRow(label: StringResource, url: String) {
    val uriHandler = LocalUriHandler.current
    SettingsItem(
        title = stringResource(label),
        onClick = { uriHandler.openUri(url) },
        trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(20.dp), tint = DesignColors.InkFaint) },
    )
}

/** Informational only: the app build and the JS bundle revisions in effect ("—" until a bundle has run). */
@Composable
private fun VersionsRow(graph: AppGraph) {
    val engine by remember(graph) { graph.runningBundles?.engineFlow ?: flowOf(null) }.collectAsStateWithLifecycle(initialValue = null)
    val player by remember(graph) { graph.runningBundles?.playerFlow ?: flowOf(null) }.collectAsStateWithLifecycle(initialValue = null)
    val parts = listOfNotNull(
        graph.appVersionName?.let { name ->
            stringResource(Res.string.settings_versions_app, name, graph.appVersionCode?.toString() ?: "—")
        },
        stringResource(Res.string.settings_versions_engine, engine?.toString() ?: "—"),
        stringResource(Res.string.settings_versions_player, player?.toString() ?: "—"),
    )
    SettingsItem(title = stringResource(Res.string.settings_versions), subtitle = parts.joinToString(" · "))
}

/** Settings → Open source licenses: the shipped third-party components ([OssComponents]) in the
 *  ElevatedBarDialog idiom (see [LocalePickerDialog]). */
@Composable
private fun LicensesRow() {
    var open by remember { mutableStateOf(false) }
    SettingsItem(title = stringResource(Res.string.settings_licenses), chevron = true, onClick = { open = true })
    if (open) {
        val listState = rememberLazyListState()
        val uriHandler = LocalUriHandler.current
        ElevatedBarDialog(
            title = stringResource(Res.string.settings_licenses),
            onDismiss = { open = false },
            canScrollBackward = listState.canScrollBackward,
            canScrollForward = listState.canScrollForward,
            buttons = { DialogSecondaryButton(stringResource(Res.string.dialog_cancel)) { open = false } },
        ) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
                item("intro") {
                    Text(
                        stringResource(Res.string.settings_licenses_intro),
                        style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
                items(OssComponents, key = { it.name }) { c ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { uriHandler.openUri(c.url) }
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                c.name,
                                style = TextStyle(fontSize = 13.sp, color = DesignColors.Ink),
                            )
                            c.scope?.let {
                                Text(
                                    it,
                                    style = TextStyle(fontSize = 11.sp, color = DesignColors.InkMuted),
                                    modifier = Modifier.padding(top = DesignSpacing.Space2),
                                )
                            }
                        }
                        Text(
                            c.license,
                            style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The content-region picker. [current] is the WORKING region — YouTube's own answer, whether
 * IP-derived or following a pick, so there is no separate "automatic" entry: the row always shows
 * a concrete region and selecting one is a plain write. The menu runs to ~100 entries, so picking
 * happens in a dialog, not a dropdown.
 */
@Composable
private fun ContentLocaleRow(
    title: String,
    current: String,
    options: List<YtLocaleOption>,
    loading: Boolean,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    fun labelOf(code: String) = options.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code
    SettingsItem(
        title = title,
        icon = rememberVectorPainter(Icons.Outlined.OndemandVideo),
        value = labelOf(current),
        chevron = true,
        onClick = { open = true },
    )
    if (open) {
        LocalePickerDialog(
            title = title,
            entries = options,
            current = current,
            loading = loading,
            onSelect = { code -> onSelect(code); open = false },
            onDismiss = { open = false },
        )
    }
}

/**
 * A scrollable single-choice dialog, opened on the row that shows the current choice. While the
 * menus are still being fetched and there is nothing to offer beyond Automatic, a spinner says so
 * (a stale-but-usable list from the previous locale is shown instead of the spinner). Custom
 * layout, not [AlertDialog]'s slots (those inset the content into a floating panel): the list is
 * full-bleed on [DesignPalette.Surface], and the fixed title/button bars sit on
 * [DesignPalette.SurfaceElevated] behind a divider, casting a shadow onto the list while content
 * continues past their edge — the ElevatedBarColumn idiom.
 */
@Composable
internal fun LocalePickerDialog(
    title: String,
    entries: List<YtLocaleOption>,
    current: String,
    loading: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    fun isCurrent(code: String) = code.equals(current, ignoreCase = true)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = entries.indexOfFirst { isCurrent(it.code) }.coerceAtLeast(0),
    )
    ElevatedBarDialog(
        title = title,
        onDismiss = onDismiss,
        canScrollBackward = listState.canScrollBackward,
        canScrollForward = listState.canScrollForward,
        buttons = { DialogSecondaryButton(stringResource(Res.string.dialog_cancel), onClick = onDismiss) },
    ) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
            items(entries, key = { it.code }) { option ->
                val selected = isCurrent(option.code)
                Text(
                    option.label,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) DesignColors.AccentText else DesignColors.Ink,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(option.code) }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
            if (loading && entries.size <= 1) {
                item("loading") {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(28.dp), color = DesignColors.Accent)
                    }
                }
            }
        }
    }
}

/** M3's stock 52×32 Switch reads oversized against the row text — scaled to row weight.
 *  scale() shrinks the visual only (the layout slot stays M3's), which is fine in a text-tall row. */
@Composable
internal fun CompactSwitch(checked: Boolean) {
    Switch(checked = checked, onCheckedChange = null, modifier = Modifier.scale(0.8f))
}

/** "" = follow system, per [AppSettings.theme]. */
private val ThemeOptions: List<Pair<String, StringResource>> = listOf(
    "" to Res.string.settings_theme_system,
    "light" to Res.string.settings_theme_light,
    "dark" to Res.string.settings_theme_dark,
    "amoled" to Res.string.settings_theme_amoled,
)

@Composable
private fun ThemeRow(current: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val title = stringResource(Res.string.settings_theme)
    val entries = ThemeOptions.map { (value, label) -> YtLocaleOption(value, stringResource(label)) }
    val selected = (ThemeOptions.firstOrNull { it.first == current } ?: ThemeOptions.first()).first
    SettingsItem(
        title = title,
        icon = rememberVectorPainter(Icons.Outlined.Palette),
        value = entries.first { it.code == selected }.label,
        chevron = true,
        onClick = { open = true },
    )
    if (open) {
        LocalePickerDialog(
            title = title,
            entries = entries,
            current = selected,
            loading = false,
            onSelect = { value -> onSelect(value); open = false },
            onDismiss = { open = false },
        )
    }
}

/** ONE language, always a concrete pick (the first launch seeded it) — no "system" entry. */
@Composable
private fun LanguageRow(current: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingsItem(
        title = stringResource(Res.string.settings_language),
        icon = rememberVectorPainter(Icons.Outlined.Public),
        value = UiLanguages.firstOrNull { it.tag == current }?.nativeName ?: current,
        chevron = true,
        onClick = { open = true },
    )
    if (open) {
        val entries = remember { UiLanguages.map { YtLocaleOption(it.tag, it.nativeName) } }
        LocalePickerDialog(
            title = stringResource(Res.string.settings_language),
            entries = entries,
            current = current,
            loading = false,
            onSelect = { tag -> onSelect(tag); open = false },
            onDismiss = { open = false },
        )
    }
}
