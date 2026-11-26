package io.github.yeasirrifat.musico.desktop

import io.github.yeasirrifat.musico.settings.StringBackedSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The desktop [io.github.yeasirrifat.musico.settings.SettingsStore], one [AppStore] row per key. */
internal class AppStoreSettings private constructor(private val store: AppStore) : StringBackedSettingsStore() {
    override suspend fun persist(key: String, value: String) {
        withContext(Dispatchers.IO) { store.putSetting(key, value) }
    }

    override suspend fun erase(key: String) {
        withContext(Dispatchers.IO) { store.removeSetting(key) }
    }

    companion object {
        suspend fun open(store: AppStore): AppStoreSettings = withContext(Dispatchers.IO) {
            AppStoreSettings(store).apply { seed(store.settings()) }
        }
    }
}
