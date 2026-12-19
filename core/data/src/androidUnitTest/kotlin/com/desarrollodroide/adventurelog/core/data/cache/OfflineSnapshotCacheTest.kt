package com.desarrollodroide.adventurelog.core.data.cache

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OfflineSnapshotCacheTest {

    @Serializable
    data class SampleDashboardSnapshot(
        val nextTripTitle: String,
        val provincesLit: Int,
        val items: List<String> = emptyList(),
    )

    @Serializable
    data class SampleWeatherSnapshot(
        val adcode: String,
        val city: String,
        val tempC: Int,
    )

    @Test
    fun atomicWriteAndReadAcrossStandardKeysAndOverwrite() = runTest {
        val dir = createTempCacheDir()
        try {
            var now = 1_700_000_000_000L
            val cache = OfflineSnapshotCache(directory = dir, clock = { now })

            val dashboard = SampleDashboardSnapshot(
                nextTripTitle = "玉溪抚仙湖环湖",
                provincesLit = 12,
                items = listOf("身份证", "充电宝"),
            )
            val weather = SampleWeatherSnapshot(
                adcode = "530400",
                city = "玉溪市",
                tempC = 16,
            )

            assertTrue(cache.put("home_dashboard", dashboard))
            assertTrue(cache.put("weather_530400", weather))
            assertTrue(cache.put("trip_detail_yuxi-2026", dashboard))
            assertTrue(cache.put("packing_templates", listOf("身份证", "驾照", "雨伞")))
            assertTrue(cache.put("../traversal/key:测试", weather))

            val snap = cache.getSnapshot<SampleDashboardSnapshot>("home_dashboard")
            assertNotNull(snap)
            assertEquals(dashboard, snap.data)
            assertEquals(1_700_000_000_000L, snap.savedAtEpochMs)

            assertEquals(weather, cache.get<SampleWeatherSnapshot>("weather_530400"))
            assertEquals(listOf("身份证", "驾照", "雨伞"), cache.get<List<String>>("packing_templates"))
            assertEquals(weather, cache.get<SampleWeatherSnapshot>("../traversal/key:测试"))

            // Overwrite atomically updates payload and timestamp without leaving .part files behind.
            now = 1_700_000_060_000L
            val updatedWeather = weather.copy(tempC = 19)
            assertTrue(cache.put("weather_530400", updatedWeather))

            val updatedSnap = cache.getSnapshot<SampleWeatherSnapshot>("weather_530400")
            assertNotNull(updatedSnap)
            assertEquals(19, updatedSnap.data.tempC)
            assertEquals(1_700_000_060_000L, updatedSnap.savedAtEpochMs)

            val leftoverTempFiles = dir.listFiles().orEmpty().filter { it.name.endsWith(".part") }
            assertTrue(leftoverTempFiles.isEmpty(), "atomic write must clean up all .part temp files")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun corruptedJsonAndIoExceptionsDegradeGracefullyToNull() = runTest {
        val dir = createTempCacheDir()
        try {
            val cache = OfflineSnapshotCache(directory = dir, clock = { 1_700_000_000_000L })
            assertTrue(
                cache.put(
                    "weather_110101",
                    SampleWeatherSnapshot(adcode = "110101", city = "北京市", tempC = 5),
                ),
            )

            // Corrupt the persisted JSON file on disk directly.
            val sanitizedKey = OfflineSnapshotCache.sanitizeSnapshotKey("weather_110101")!!
            val backingFile = File(dir, "$sanitizedKey.json")
            assertTrue(backingFile.isFile)
            backingFile.writeText("{corrupted-json-without-closing-brace", Charsets.UTF_8)

            assertNull(cache.getSnapshot<SampleWeatherSnapshot>("weather_110101"))
            assertNull(cache.get<SampleWeatherSnapshot>("weather_110101"))
            assertTrue(cache.isExpired("weather_110101", ttlMs = 60_000L))

            // Type-mismatched JSON envelope also returns null without throwing.
            backingFile.writeText("""{"data":{"adcode":123,"missingRequired":true},"savedAtEpochMs":100}""", Charsets.UTF_8)
            assertNull(cache.getSnapshot<SampleWeatherSnapshot>("weather_110101"))

            // Blank keys never touch disk or throw.
            assertFalse(cache.put("   ", "ignored"))
            assertNull(cache.getSnapshot<String>(""))
            assertFalse(cache.remove(""))

            // Underlying store throwing IOException on every operation must never escape.
            val failingStore = object : OfflineSnapshotStore {
                override fun readText(sanitizedKey: String): String? = throw IOException("simulated read error")
                override fun writeTextAtomically(sanitizedKey: String, content: String): Unit = throw IOException("simulated disk full")
                override fun delete(sanitizedKey: String): Boolean = throw IOException("simulated delete error")
                override fun deleteAll(): Unit = throw IOException("simulated clear error")
            }
            val failingCache = OfflineSnapshotCache(store = failingStore)
            assertFalse(failingCache.put("home_dashboard", "value"))
            assertNull(failingCache.getSnapshot<String>("home_dashboard"))
            assertNull(failingCache.get<String>("home_dashboard"))
            assertTrue(failingCache.isExpired("home_dashboard", ttlMs = 60_000L))
            assertFalse(failingCache.remove("home_dashboard"))
            failingCache.clearAll()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun ttlExpirationDeterminesFreshVsExpiredSnapshots() = runTest {
        val dir = createTempCacheDir()
        try {
            var now = 1_700_000_000_000L
            val ttlMs = 30 * 60_000L // 30 minutes
            val cache = OfflineSnapshotCache(directory = dir, clock = { now })

            val payload = SampleWeatherSnapshot(adcode = "530100", city = "昆明市", tempC = 18)
            assertTrue(cache.put("weather_530100", payload))

            // Fresh right after save
            val initialSnap = cache.getSnapshot<SampleWeatherSnapshot>("weather_530100")
            assertNotNull(initialSnap)
            assertFalse(initialSnap.isExpired(ttlMs, nowEpochMs = now))
            assertFalse(cache.isExpired("weather_530100", ttlMs))
            assertEquals(payload, cache.get<SampleWeatherSnapshot>("weather_530100", ttlMs = ttlMs))

            // Still fresh 1 ms before TTL boundary
            now += ttlMs - 1L
            assertFalse(initialSnap.isExpired(ttlMs, nowEpochMs = now))
            assertFalse(cache.isExpired("weather_530100", ttlMs))
            assertEquals(payload, cache.get<SampleWeatherSnapshot>("weather_530100", ttlMs = ttlMs))

            // Expired at TTL boundary
            now += 1L
            assertTrue(initialSnap.isExpired(ttlMs, nowEpochMs = now))
            assertTrue(cache.isExpired("weather_530100", ttlMs))
            assertNull(cache.get<SampleWeatherSnapshot>("weather_530100", ttlMs = ttlMs))

            // Raw snapshot envelope remains readable for offline fallback display when ttlMs is omitted
            assertEquals(payload, cache.getSnapshot<SampleWeatherSnapshot>("weather_530100")?.data)

            // Non-positive TTL is always considered expired
            assertTrue(initialSnap.isExpired(ttlMs = 0L, nowEpochMs = 1_700_000_000_000L))
            assertTrue(cache.isExpired("weather_530100", ttlMs = -1L))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun removeSingleKeyAndClearAllSnapshots() = runTest {
        val dir = createTempCacheDir()
        try {
            val cache = OfflineSnapshotCache(directory = dir, clock = { 1_700_000_000_000L })
            assertTrue(cache.put("home_dashboard", "dashboard_v1"))
            assertTrue(cache.put("trip_detail_101", "trip_101"))
            assertTrue(cache.put("packing_templates", listOf("身份证")))

            assertTrue(cache.remove("trip_detail_101"))
            assertFalse(cache.remove("trip_detail_101"))
            assertNull(cache.get<String>("trip_detail_101"))
            assertEquals("dashboard_v1", cache.get<String>("home_dashboard"))
            assertEquals(listOf("身份证"), cache.get<List<String>>("packing_templates"))

            cache.clearAll()
            assertNull(cache.get<String>("home_dashboard"))
            assertNull(cache.get<List<String>>("packing_templates"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun storageAndJsonCallbacksRunOnInjectedIoDispatcher() = runTest {
        val ioThreadName = "snapshot-io-test"
        val storeThreads = mutableListOf<String>()
        val jsonThreads = mutableListOf<String>()
        val values = mutableMapOf<String, String>()
        val store = object : OfflineSnapshotStore {
            private fun record() {
                storeThreads += Thread.currentThread().name
            }

            override fun readText(sanitizedKey: String): String? {
                record()
                return values[sanitizedKey]
            }

            override fun writeTextAtomically(sanitizedKey: String, content: String) {
                record()
                values[sanitizedKey] = content
            }

            override fun delete(sanitizedKey: String): Boolean {
                record()
                return values.remove(sanitizedKey) != null
            }

            override fun deleteAll() {
                record()
                values.clear()
            }
        }
        val threadAwareSerializer = object : KSerializer<String> {
            override val descriptor: SerialDescriptor =
                PrimitiveSerialDescriptor("ThreadAwareString", PrimitiveKind.STRING)

            override fun serialize(encoder: Encoder, value: String) {
                jsonThreads += Thread.currentThread().name
                encoder.encodeString(value)
            }

            override fun deserialize(decoder: Decoder): String {
                jsonThreads += Thread.currentThread().name
                return decoder.decodeString()
            }
        }
        val executor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, ioThreadName) }
        val ioDispatcher = executor.asCoroutineDispatcher()
        try {
            val cache = OfflineSnapshotCache(
                store = store,
                clock = { 1_000L },
                ioDispatcher = ioDispatcher,
            )

            assertTrue(cache.put("thread_check", "payload", threadAwareSerializer))
            assertEquals(
                "payload",
                cache.getSnapshot("thread_check", threadAwareSerializer)?.data,
            )
            assertFalse(cache.isExpired("thread_check", ttlMs = 60_000L))
            assertTrue(cache.remove("thread_check"))
            assertTrue(cache.put("thread_check", "payload", threadAwareSerializer))
            cache.clearAll()

            assertTrue(values.isEmpty())
            assertTrue(storeThreads.size >= 6)
            assertEquals(setOf(ioThreadName), storeThreads.toSet())
            assertEquals(3, jsonThreads.size)
            assertEquals(setOf(ioThreadName), jsonThreads.toSet())
        } finally {
            ioDispatcher.close()
        }
    }

    private fun createTempCacheDir(): File =
        Files.createTempDirectory("offline_snapshot_cache_test_").toFile()
}
