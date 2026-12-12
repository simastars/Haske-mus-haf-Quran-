package com.simastar.quran.data

import android.database.sqlite.SQLiteDatabase

/** A read-only row from a query, read by column position. */
interface SqlRow {
    fun int(index: Int): Int
    fun string(index: Int): String
}

/** Minimal read-only SQL access, so the repository logic can be tested on a plain JVM. */
interface SqlReader {
    fun <T> query(sql: String, args: List<Any>, map: (SqlRow) -> T): List<T>
}

/** Android implementation over the bundled SQLite database. */
class AndroidSqlReader(private val database: () -> SQLiteDatabase) : SqlReader {
    override fun <T> query(sql: String, args: List<Any>, map: (SqlRow) -> T): List<T> =
        database().rawQuery(sql, args.map { it.toString() }.toTypedArray()).use { c ->
            val row = object : SqlRow {
                override fun int(index: Int) = c.getInt(index)
                override fun string(index: Int): String = c.getString(index)
            }
            val out = ArrayList<T>(c.count)
            while (c.moveToNext()) out += map(row)
            out
        }
}
