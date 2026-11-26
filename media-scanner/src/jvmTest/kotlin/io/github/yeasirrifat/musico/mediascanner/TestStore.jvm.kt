package io.github.yeasirrifat.musico.mediascanner

import app.cash.sqldelight.db.SqlDriver
import io.github.yeasirrifat.musico.mediastore.mediaStoreJdbcDriver

internal actual fun newTestDriver(): SqlDriver = mediaStoreJdbcDriver(":memory:")
