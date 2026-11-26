package io.github.yeasirrifat.musico.mediastore

import app.cash.sqldelight.db.SqlDriver

internal actual fun testSqlDriver(): SqlDriver = mediaStoreJdbcDriver(":memory:")
