package com.simastar.quran.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

/** Checks the asset copy and that the Android SQLite reader returns real rows. */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class QuranDatabaseTest {
    private lateinit var dir: File
    private lateinit var database: QuranDatabase

    @Before fun setUp() {
        dir = Files.createTempDirectory("qdb").toFile()
        database = QuranDatabase(File(dir, "quran.db"), { QuranRepositoryTest.bundledDb().inputStream() })
    }

    @After fun tearDown() { database.close(); dir.deleteRecursively() }

    @Test fun `android reader reads the bundled database`() {
        val reader = AndroidSqlReader { database.get() }
        assertEquals(listOf(6236), reader.query("SELECT count(*) FROM ayah", emptyList()) { it.int(0) })
        assertEquals(listOf("البقرة"), reader.query("SELECT name_ar FROM surah WHERE number = ?", listOf(2)) { it.string(0) })
    }

    @Test fun `copies once and recopies when the version file is stale`() {
        database.get(); database.close()
        val versionFile = File(dir, "quran.db.version")
        assertEquals(QuranDatabase.ASSET_VERSION.toString(), versionFile.readText())
        val stamp = File(dir, "quran.db").lastModified()
        database.ensureCopied()
        assertEquals(stamp, File(dir, "quran.db").lastModified())
        versionFile.writeText("0")
        File(dir, "quran.db").writeText("corrupt")
        database.ensureCopied()
        assertEquals(QuranRepositoryTest.bundledDb().length(), File(dir, "quran.db").length())
    }
}
