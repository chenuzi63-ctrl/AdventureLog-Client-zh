package com.desarrollodroide.adventurelog.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalMetaTest {
    @Test
    fun createsSchemaAndReplacesValueByKey() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            AdventureLogLocalDatabase.Schema.create(driver)
            val queries = AdventureLogLocalDatabase(driver).localMetaQueries
            assertNull(queries.selectByKey("version").executeAsOneOrNull())
            queries.upsert("version", "1")
            assertEquals("1", queries.selectByKey("version").executeAsOne())
            queries.upsert("version", "2")
            assertEquals("2", queries.selectByKey("version").executeAsOne())
        } finally {
            driver.close()
        }
    }
}
