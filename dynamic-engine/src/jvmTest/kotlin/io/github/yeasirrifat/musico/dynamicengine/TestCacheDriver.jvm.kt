package io.github.yeasirrifat.musico.dynamicengine

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.github.yeasirrifat.musico.dynamicengine.db.CacheDatabase
import java.util.Properties

internal actual fun testCacheDriver(): SqlDriver =
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), CacheDatabase.Schema)
