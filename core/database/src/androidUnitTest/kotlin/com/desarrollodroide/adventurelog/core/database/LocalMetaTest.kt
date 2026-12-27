package com.desarrollodroide.adventurelog.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalMetaTest {
    @Test
    fun createsSchemaAndReplacesValueByKey() {
        val driver = newTestDriver()
        try {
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
