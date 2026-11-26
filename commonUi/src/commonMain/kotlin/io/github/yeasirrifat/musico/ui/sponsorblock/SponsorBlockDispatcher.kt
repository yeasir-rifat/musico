package io.github.yeasirrifat.musico.ui.sponsorblock

import kotlinx.coroutines.CoroutineDispatcher

/** Single thread for SponsorBlock SQLite work (JdbcSqliteDriver is thread-local). */
internal expect fun sponsorBlockDispatcher(): CoroutineDispatcher
