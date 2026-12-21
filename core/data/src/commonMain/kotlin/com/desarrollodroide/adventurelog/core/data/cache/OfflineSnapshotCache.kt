package com.desarrollodroide.adventurelog.core.data.cache

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.serializer

/**
 * Platform wall-clock epoch milliseconds used as the default clock for [OfflineSnapshotCache].
 */
internal expect fun currentEpochMillis(): Long

/**
 * Low-level text storage abstraction backing [OfflineSnapshotCache].
 *
 * Implementations receive an already-sanitized key (guaranteed alphanumeric + `_` / `-` only)
 * and may throw on IO failures; [OfflineSnapshotCache] catches all exceptions safely.
 */
interface OfflineSnapshotStore {
    fun readText(sanitizedKey: String): String?
    fun writeTextAtomically(sanitizedKey: String, content: String)
    fun delete(sanitizedKey: String): Boolean
    fun deleteAll()
}

/**
 * Envelope persisted by [OfflineSnapshotCache], pairing [data] with [savedAtEpochMs].
 */
@Serializable
data class OfflineSnapshot<T>(
    val data: T,
    val savedAtEpochMs: Long,
) {
    /**
     * Returns `true` when this snapshot's age relative to [nowEpochMs] is at least [ttlMs],
     * or when [ttlMs] is non-positive.
     */
    fun isExpired(ttlMs: Long, nowEpochMs: Long = currentEpochMillis()): Boolean {
        if (ttlMs <= 0L) return true
        return (nowEpochMs - savedAtEpochMs) >= ttlMs
    }
}

/**
 * Point-in-time probe captured before a repository call so callers can deterministically detect
 * whether an offline snapshot fallback was served without modifying repository return types.
 */
data class SnapshotProbe(
    val safeKey: String?,
    val hadSnapshot: Boolean,
    val writeCount: Long,
)

/**
 * Lightweight local JSON snapshot cache for weak-network / offline resilience.
 *
 * Supports atomic write, read, TTL expiration checks, and key/global clearing for keys such as
 * `home_dashboard`, `trip_detail_<id>`, `weather_<adcode>`, and `packing_templates`.
 * All IO and JSON serialization/deserialization errors are caught and degraded to `null` / `false`
 * so corrupted files or disk errors never crash the app.
 */
class OfflineSnapshotCache(
    private val store: OfflineSnapshotStore,
    private val json: Json = DefaultJson,
    private val clock: () -> Long = { currentEpochMillis() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** Serializes every file operation with the in-memory write counters. */
    private val mutex = Mutex()
    private val writeCounts = mutableMapOf<String, Long>()

    /**
     * Atomically persists [value] under [key] stamped with the current epoch time.
     * Returns `true` on success, or `false` if [key] is blank or an IO / serialization error occurs.
     */
    suspend fun <T> put(key: String, value: T, serializer: KSerializer<T>): Boolean {
        val safeKey = sanitizeSnapshotKey(key) ?: return false
        return withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    val snapshot = OfflineSnapshot(data = value, savedAtEpochMs = clock())
                    val encoded = json.encodeToString(OfflineSnapshot.serializer(serializer), snapshot)
                    store.writeTextAtomically(safeKey, encoded)
                    writeCounts[safeKey] = (writeCounts[safeKey] ?: 0L) + 1L
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    /**
     * Reified convenience overload of [put].
     */
    suspend inline fun <reified T> put(key: String, value: T): Boolean =
        put(key, value, serializer())

    /**
     * Reads the [OfflineSnapshot] envelope (including [OfflineSnapshot.savedAtEpochMs]) for [key],
     * returning `null` if absent, corrupted, or unreadable.
     */
    suspend fun <T> getSnapshot(key: String, serializer: KSerializer<T>): OfflineSnapshot<T>? {
        val safeKey = sanitizeSnapshotKey(key) ?: return null
        return withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    val raw = store.readText(safeKey) ?: return@withLock null
                    json.decodeFromString(OfflineSnapshot.serializer(serializer), raw)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    /**
     * Reified convenience overload of [getSnapshot].
     */
    suspend inline fun <reified T> getSnapshot(key: String): OfflineSnapshot<T>? =
        getSnapshot(key, serializer())

    /**
     * Reads the payload stored under [key]. When [ttlMs] is non-null, returns `null` if the
     * snapshot is expired relative to this cache's [clock].
     */
    suspend fun <T> get(key: String, serializer: KSerializer<T>, ttlMs: Long? = null): T? {
        val snapshot = getSnapshot(key, serializer) ?: return null
        if (ttlMs != null && snapshot.isExpired(ttlMs, nowEpochMs = clock())) {
            return null
        }
        return snapshot.data
    }

    /**
     * Reified convenience overload of [get].
     */
    suspend inline fun <reified T> get(key: String, ttlMs: Long? = null): T? =
        get(key, serializer(), ttlMs)

    /**
     * Checks whether the snapshot under [key] is missing, unreadable, or older than [ttlMs].
     */
    suspend fun isExpired(key: String, ttlMs: Long): Boolean {
        if (ttlMs <= 0L) return true
        val safeKey = sanitizeSnapshotKey(key) ?: return true
        return withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    val raw = store.readText(safeKey) ?: return@withLock true
                    val savedAt = json.parseToJsonElement(raw)
                        .jsonObject["savedAtEpochMs"]
                        ?.jsonPrimitive
                        ?.longOrNull
                        ?: return@withLock true
                    (clock() - savedAt) >= ttlMs
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    true
                }
            }
        }
    }

    /**
     * Deletes the cached snapshot for [key]. Returns `true` if a stored entry was removed.
     */
    suspend fun remove(key: String): Boolean {
        val safeKey = sanitizeSnapshotKey(key) ?: return false
        return withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    val deleted = store.delete(safeKey)
                    writeCounts.remove(safeKey)
                    deleted
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    /**
     * Alias for [remove] to clear a single snapshot key safely.
     */
    suspend fun clear(key: String): Boolean = remove(key)

    /**
     * Clears all cached snapshots without throwing on IO errors.
     */
    suspend fun clearAll() {
        withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    store.deleteAll()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Swallow IO errors to keep offline cache teardown crash-free.
                } finally {
                    writeCounts.clear()
                }
            }
        }
    }

    /**
     * Captures whether [key] currently has a persisted snapshot and its monotonic write count
     * before executing a network-first repository read.
     */
    suspend fun probe(key: String): SnapshotProbe {
        val safeKey = sanitizeSnapshotKey(key)
            ?: return SnapshotProbe(safeKey = null, hadSnapshot = false, writeCount = 0L)
        return withContext(ioDispatcher) {
            mutex.withLock {
                val exists = try {
                    store.readText(safeKey) != null
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
                SnapshotProbe(
                    safeKey = safeKey,
                    hadSnapshot = exists,
                    writeCount = writeCounts[safeKey] ?: 0L,
                )
            }
        }
    }

    /**
     * Returns `true` if a network-first read succeeded without refreshing [before]'s snapshot
     * (meaning the pre-existing offline snapshot was served as a fallback).
     */
    suspend fun didFallbackToSnapshot(before: SnapshotProbe): Boolean {
        val safeKey = before.safeKey ?: return false
        if (!before.hadSnapshot) return false
        return withContext(ioDispatcher) {
            mutex.withLock {
                if ((writeCounts[safeKey] ?: 0L) != before.writeCount) return@withLock false
                try {
                    store.readText(safeKey) != null
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    companion object {
        const val DEFAULT_DIR_NAME: String = "china_offline_snapshots"

        val DefaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        /**
         * Maps an arbitrary user/business [key] to a filesystem-safe identifier that cannot
         * traverse directories or exceed filename limits. Returns `null` when [key] is blank.
         */
        internal fun sanitizeSnapshotKey(key: String): String? {
            val trimmed = key.trim()
            if (trimmed.isEmpty()) return null
            val isSimple = trimmed.length <= 120 && trimmed.all { ch ->
                ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '_' || ch == '-'
            }
            if (isSimple) return "s_$trimmed"

            val bytes = trimmed.encodeToByteArray()
            if (bytes.size <= 48) {
                return "x_" + bytes.toHex()
            }
            val h1 = fnv1a64(bytes).toULong().toString(16).padStart(16, '0')
            val h2 = djb2a64(bytes).toULong().toString(16).padStart(16, '0')
            return "h_${h1}_${h2}_${bytes.size}"
        }

        private fun ByteArray.toHex(): String {
            val hexDigits = "0123456789abcdef"
            val chars = CharArray(size * 2)
            for (i in indices) {
                val v = this[i].toInt() and 0xFF
                chars[i * 2] = hexDigits[v ushr 4]
                chars[i * 2 + 1] = hexDigits[v and 0x0F]
            }
            return chars.concatToString()
        }

        private fun fnv1a64(bytes: ByteArray): Long {
            var hash = 0xcbf29ce484222325uL.toLong()
            for (b in bytes) {
                hash = hash xor (b.toLong() and 0xFFL)
                hash *= 0x100000001b3L
            }
            return hash
        }

        private fun djb2a64(bytes: ByteArray): Long {
            var hash = 5381L
            for (b in bytes) {
                hash = ((hash shl 5) + hash) xor (b.toLong() and 0xFFL)
            }
            return hash
        }
    }
}
