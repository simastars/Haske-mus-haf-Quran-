package com.simastar.quran.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.InputStream

/**
 * Opens the bundled, read-only Quran database. The file ships in
 * `assets/databases/quran.db` and is copied to app storage the first time,
 * and again whenever [ASSET_VERSION] changes, so a new app version can ship new data.
 */
class QuranDatabase internal constructor(
    private val target: File,
    private val openAsset: () -> InputStream,
    private val versionFile: File = File(target.parentFile, "${target.name}.version"),
) {
    constructor(context: Context) : this(
        target = context.getDatabasePath(DB_NAME),
        openAsset = { context.assets.open("databases/$DB_NAME") },
    )

    @Volatile private var db: SQLiteDatabase? = null

    fun get(): SQLiteDatabase {
        db?.let { if (it.isOpen) return it }
        synchronized(this) {
            db?.let { if (it.isOpen) return it }
            ensureCopied()
            return SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READONLY).also { db = it }
        }
    }

    fun close() = synchronized(this) { db?.close(); db = null }

    internal fun ensureCopied() {
        val current = versionFile.takeIf { it.exists() }?.readText()?.trim()?.toIntOrNull()
        if (target.exists() && current == ASSET_VERSION) return
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        openAsset().use { input -> tmp.outputStream().use { input.copyTo(it) } }
        if (target.exists()) target.delete()
        File(target.path + "-journal").delete()
        check(tmp.renameTo(target)) { "Could not install Quran database" }
        versionFile.writeText(ASSET_VERSION.toString())
    }

    companion object {
        const val DB_NAME = "quran.db"
        /** Bump when assets/databases/quran.db changes. Matches PRAGMA user_version in the file. */
        const val ASSET_VERSION = 2
    }
}
