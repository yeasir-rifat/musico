package io.github.yeasirrifat.musico.ui

import io.github.yeasirrifat.musico.settings.AppSettings
import io.github.yeasirrifat.musico.settings.SettingsStore
import io.github.yeasirrifat.musico.settings.flow

/** The user's chosen download-location folder uri (`file://` on desktop, SAF `content://` on Android), or
 *  null when unset — the headless download service's `downloadFolder` provider. */
fun SettingsStore.downloadLocationFolder(): String? =
    flow(AppSettings.downloadLocation).value.takeIf { it.isNotBlank() }
