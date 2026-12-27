package com.desarrollodroide.adventurelog.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.sql.DriverManager
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Test

class LocalBackupManagerTest {
    private val root = createTempDirectory("backup test").toFile()
    private val databases = root.resolve("databases").apply { mkdir() }
    private val db = databases.resolve("live.db")
    private val files = root.resolve("files").apply { mkdir() }
    private val storage = LocalMediaStorage(files)
    private val photo = storage.write(LocalMediaStorage.Folder.IMAGES, "photo".byteInputStream())
    private val document = storage.write(LocalMediaStorage.Folder.ATTACHMENTS, "doc".byteInputStream())
    private fun connect(file: File) = DriverManager.getConnection("jdbc:sqlite:" + file.absolutePath)
    init {
        val driver = JdbcSqliteDriver("jdbc:sqlite:" + db.absolutePath)
        try {
            AdventureLogLocalDatabase.Schema.create(driver).value
        } finally {
            driver.close()
        }
    }

    private val live = connect(db).apply {
        createStatement().use {
            it.execute("PRAGMA journal_mode=WAL")
            it.execute("PRAGMA wal_autocheckpoint=0")
            it.execute("PRAGMA user_version=1")
            it.execute("INSERT INTO local_meta VALUES ('name','lake')")
            it.execute("INSERT INTO media_attachments VALUES ('id','visit','v','image','$photo',NULL,5,0,0,1)")
        }
    }
    private var failMediaInstall = false
    private var checked = false
    private val maintenance = LocalBackupMaintenanceCoordinator()

    private fun validate(file: File, root: File) {
        checked = true
        connect(file).use { connection ->
            validateBackupContent(root) { sql, accept ->
                connection.createStatement().use { statement ->
                    statement.executeQuery(sql).use { result ->
                        while (result.next()) accept(result.getString(1))
                    }
                }
            }
        }
    }

    private fun restart() {
        val journal = RestoreJournal(db, files)
        repeat(2) { journal.recover(::validate) }
    }

    private val manager = LocalBackupManager(
        db, files, "test", 1,
        vacuumInto = { path ->
            live.prepareStatement("VACUUM INTO ?").use {
                it.setString(1, path)
                it.execute()
            }
        },
        validate = ::validate,
        maintenance = maintenance,
        closeDatabase = live::close,
        move = { from, to ->
            if (failMediaInstall && from.name == "media" && to == files.resolve("media")) {
                throw IOException("Cannot install media")
            }
            Files.move(from.toPath(), to.toPath(), ATOMIC_MOVE)
        },
    )

    @After
    fun cleanup() {
        live.close()
        root.deleteRecursively()
    }

    private fun backup() = ByteArrayOutputStream().apply { manager.exportToStream(this) }.toByteArray()

    private fun entries(): MutableMap<String, ByteArray> {
        val result = mutableMapOf<String, ByteArray>()
        ZipInputStream(backup().inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                result[entry.name] = zip.readBytes()
            }
        }
        return result
    }

    private fun archive(entries: Map<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for ((name, content) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    private fun value() = connect(db).use { connection ->
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT value FROM local_meta WHERE key='name'").use {
                check(it.next())
                it.getString(1)
            }
        }
    }

    private fun assertClean() {
        assertFalse(files.resolve("restore_pending.json").exists())
        assertFalse(root.walk().any { it.name.startsWith("backup-") || it.name.endsWith(".bak") })
    }

    private fun reject(bytes: ByteArray) {
        assertFails { manager.importFromStream(bytes.inputStream()) }
        assertFalse(live.isClosed)
        assertEquals("lake", value())
        assertEquals("photo", storage.resolve(photo).readText())
        assertEquals("doc", storage.resolve(document).readText())
        assertClean()
    }

    @Test
    fun snapshotIncludesWalAndRestoresBothMediaFolders() {
        assertTrue(databases.resolve("live.db-wal").length() > 0)
        val entries = entries()
        assertEquals(setOf("manifest.json", "adventurelog.db", photo, document), entries.keys)
        val manifest = Json.decodeFromString<BackupManifest>(entries.getValue("manifest.json").decodeToString())
        assertEquals(1, manifest.formatVersion)
        assertEquals("test", manifest.appVersion)
        assertEquals(1L, manifest.schemaVersion)
        assertEquals(2, manifest.mediaFileCount)
        assertEquals(8L, manifest.totalMediaBytes)
        assertTrue(manifest.createdAtEpochMs > 0)
        assertEquals(sha(entries.getValue("adventurelog.db")), manifest.dbSha256)
        assertContentEquals("photo".toByteArray(), entries[photo])
        assertContentEquals("doc".toByteArray(), entries[document])
        live.createStatement().use { it.execute("DELETE FROM local_meta") }
        files.resolve("media").deleteRecursively()
        val extra = storage.write(LocalMediaStorage.Folder.IMAGES, "extra".byteInputStream())
        val result = manager.importFromStream(archive(entries).inputStream())
        assertTrue(result.requiresRestart && live.isClosed && checked)
        assertEquals(manifest, result.manifest)
        assertTrue(File(db.path + ".bak").exists())
        assertEquals(MaintenancePhase.PendingRestart, maintenance.phase.value)
        assertFails { backup() }
        restart()
        assertFalse(databases.resolve("live.db-wal").exists())
        assertFalse(databases.resolve("live.db-shm").exists())
        assertEquals("lake", value())
        assertFalse(storage.resolve(extra).exists())
        assertEquals("photo", storage.resolve(photo).readText())
        assertEquals("doc", storage.resolve(document).readText())
        assertClean()
    }

    @Test
    fun restoreIntoFreshInstallation() {
        val bytes = backup()
        live.close()
        check(databases.deleteRecursively())
        check(files.resolve("media").deleteRecursively())
        assertTrue(manager.importFromStream(bytes.inputStream()).requiresRestart)
        restart()
        assertEquals("lake", value())
        assertEquals("photo", storage.resolve(photo).readText())
        assertClean()
    }

    @Test
    fun staleSidecarsAreRemovedOnSuccess() {
        val bytes = backup()
        live.close()
        for (suffix in listOf("-wal", "-shm", "-journal")) {
            File(db.path + suffix).writeText("stale")
        }
        manager.importFromStream(bytes.inputStream())
        restart()
        assertEquals(listOf(db), databases.listFiles()!!.toList())
        assertEquals("lake", value())
        assertClean()
    }

    @Test
    fun truncatedZipAndMissingManifestAreRejected() {
        val bytes = backup()
        reject(bytes.copyOf(bytes.size - 10))
        reject(archive(entries() - "manifest.json"))
    }

    @Test
    fun incompatibleVersionIsRejected() {
        val entries = entries()
        entries["manifest.json"] = entries.getValue("manifest.json").decodeToString()
            .replace("\"formatVersion\":1", "\"formatVersion\":2").toByteArray()
        reject(archive(entries))
    }

    @Test
    fun checksumMismatchStopsBeforeOpeningSnapshot() {
        val entries = entries()
        checked = false
        entries.getValue("adventurelog.db")[0] = 0
        reject(archive(entries))
        assertFalse(checked)
    }

    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

    @Test
    fun invalidDatabaseWithMatchingHashIsRejected() {
        val entries = entries()
        val dbBytes = entries.getValue("adventurelog.db")
        val original = sha(dbBytes)
        dbBytes.fill(42)
        entries["manifest.json"] = entries.getValue("manifest.json").decodeToString()
            .replace(original, sha(dbBytes)).toByteArray()
        reject(archive(entries))
        assertTrue(checked)
    }

    @Test
    fun zipSlipIsRejected() {
        val entries = entries()
        for (path in listOf("../escape", "media/images/../../../escape", "media/images/..\\escape")) {
            reject(archive(entries + (path to byteArrayOf(1))))
            assertFalse(files.resolve("escape").exists())
        }
    }

    @Test
    fun lastMoveFailureRollsBackDatabaseAndMedia() {
        val bytes = backup()
        live.createStatement().use { it.execute("UPDATE local_meta SET value='hill'") }
        storage.resolve(photo).writeText("new")
        failMediaInstall = true
        assertFailsWith<IOException> { manager.importFromStream(bytes.inputStream()) }
        assertTrue(live.isClosed)
        assertEquals("hill", value())
        assertEquals("new", storage.resolve(photo).readText())
        assertClean()
    }

    @Test
    fun startupRestoresPreviousGenerationWhenInstalledDatabaseIsDamaged() {
        val bytes = backup()
        live.createStatement().use { it.execute("UPDATE local_meta SET value='hill'") }
        storage.resolve(photo).writeText("old")
        manager.importFromStream(bytes.inputStream())
        db.writeText("damaged")
        restart()
        assertEquals("hill", value())
        assertEquals("old", storage.resolve(photo).readText())
        assertClean()
    }

    @Test
    fun interruptedInstallationRollsBackOnNextLaunch() {
        live.close()
        val candidate = root.resolve("candidate.db").apply { writeText("new") }
        val staged = root.resolve("staged").apply { mkdir() }
        // Stop after installing the database but before installing the media, without in-process undo.
        assertFailsWith<IOException> {
            RestoreJournal(db, files).install(candidate, staged) { from, to ->
                if (from == staged) throw IOException("interrupted")
                Files.move(from.toPath(), to.toPath(), ATOMIC_MOVE)
            }
        }
        assertTrue(files.resolve("restore_pending.json").isFile)
        restart()
        assertEquals("lake", value())
        assertEquals("photo", storage.resolve(photo).readText())
        assertClean()
    }

    @Test
    fun missingMediaAtStartupRollsBackBothDatabaseAndMedia() {
        val bytes = backup()
        live.createStatement().use { it.execute("UPDATE local_meta SET value='hill'") }
        storage.resolve(photo).writeText("old")
        manager.importFromStream(bytes.inputStream())
        check(storage.resolve(photo).delete())
        restart()
        assertEquals("hill", value())
        assertEquals("old", storage.resolve(photo).readText())
        assertClean()
    }

    @Test
    fun missingTableWithCorrectDigestIsRejected() {
        val entries = entries()
        val copy = root.resolve("copy.db")
        val original = entries.getValue("adventurelog.db")
        copy.writeBytes(original)
        connect(copy).use { it.createStatement().use { sql -> sql.execute("DROP TABLE local_meta") } }
        val modified = copy.readBytes()
        entries["adventurelog.db"] = modified
        entries["manifest.json"] = entries.getValue("manifest.json").decodeToString()
            .replace(sha(original), sha(modified)).toByteArray()
        reject(archive(entries))
    }

    @Test
    fun missingReferenceWithMatchingMediaTotalsIsRejected() {
        val entries = entries()
        entries["media/images/other.bin"] = checkNotNull(entries.remove(photo))
        reject(archive(entries))
    }

    @Test
    fun exportValidatesBeforeWritingAndRejectsReentry() {
        maintenance.run(MaintenancePhase.Restoring) { assertFails { backup() } }
        storage.resolve(photo).delete()
        val output = ByteArrayOutputStream()
        assertFails { manager.exportToStream(output) }
        assertEquals(0, output.size())
        assertEquals(MaintenancePhase.Idle, maintenance.phase.value)
    }

    @Test
    fun failedExportCleansSnapshot() {
        assertFailsWith<IOException> {
            manager.exportToStream(object : OutputStream() {
                override fun write(b: Int) = throw IOException("Full")
            })
        }
        assertClean()
    }
}
