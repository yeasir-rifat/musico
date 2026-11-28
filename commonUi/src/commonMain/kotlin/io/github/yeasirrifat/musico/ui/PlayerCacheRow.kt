package io.github.yeasirrifat.musico.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeasirrifat.musico.dynamicengine.yt.YtLocaleOption
import io.github.yeasirrifat.musico.settings.AppSettings
import io.github.yeasirrifat.musico.settings.flow
import io.github.yeasirrifat.musico.settings.put
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.download_size_gb
import io.github.yeasirrifat.musico.ui.resources.download_size_mb
import io.github.yeasirrifat.musico.ui.resources.settings_player_cache
import io.github.yeasirrifat.musico.ui.resources.settings_player_cache_off
import io.github.yeasirrifat.musico.ui.resources.settings_player_cache_summary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

private val PlayerCacheSizesMb = listOf(0, 128, 256, 512, 1_024, 2_048, 5_120, 10_240)

/** Settings → Player cache: the size limit, with how much is used and how much cache hits saved. */
@Composable
internal fun PlayerCacheRow(graph: AppGraph) {
    val cache = graph.playerCache ?: return
    val scope = rememberCoroutineScope()
    val maxMb by remember(graph) { graph.settings.flow(AppSettings.playerCacheMaxMb) }.collectAsStateWithLifecycle()
    val saved by remember(cache) { cache.stats?.hitBytes ?: MutableStateFlow(0L) }.collectAsStateWithLifecycle()
    var used by remember { mutableStateOf(0L) }
    LaunchedEffect(cache, maxMb, saved) { used = withContext(Dispatchers.IO) { cache.blobs.totalSize() } }
    var open by remember { mutableStateOf(false) }
    val title = stringResource(Res.string.settings_player_cache)
    SettingsItem(
        title = title,
        subtitle = if (maxMb > 0) {
            stringResource(
                Res.string.settings_player_cache_summary,
                cacheSizeLabel(maxMb * 1024L * 1024L),
                cacheSizeLabel(used),
                cacheSizeLabel(saved),
            )
        } else {
            stringResource(Res.string.settings_player_cache_off)
        },
        value = maxLabel(maxMb),
        chevron = true,
        onClick = { open = true },
    )
    if (open) {
        val entries = PlayerCacheSizesMb.map { mb -> YtLocaleOption(mb.toString(), maxLabel(mb)) }
        LocalePickerDialog(
            title = title,
            entries = entries,
            current = maxMb.toString(),
            loading = false,
            onSelect = { mb ->
                open = false
                scope.launch { graph.settings.put(AppSettings.playerCacheMaxMb, mb.toInt()) }
            },
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun maxLabel(mb: Int): String =
    if (mb > 0) cacheSizeLabel(mb * 1024L * 1024L) else stringResource(Res.string.settings_player_cache_off)

/** Binary units, like the size choices: "2 GB", "1.4 GB", "12.4 MB", "512 MB". */
@Composable
internal fun cacheSizeLabel(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    if (mb < 1024) {
        val text = if (mb < 100) ((mb * 10).roundToLong() / 10.0).toString() else mb.roundToLong().toString()
        return stringResource(Res.string.download_size_mb, text)
    }
    val tenths = (mb / 1024 * 10).roundToLong()
    val gb = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    return stringResource(Res.string.download_size_gb, gb)
}
