package com.simastar.quran.data

import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/** Test-only [SqlReader] over JDBC SQLite, so repository tests run without an Android runtime. */
class JdbcSqlReader(file: File) : SqlReader, AutoCloseable {
    private val conn: Connection = DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")

    override fun <T> query(sql: String, args: List<Any>, map: (SqlRow) -> T): List<T> =
        conn.prepareStatement(sql).use { st ->
            args.forEachIndexed { i, a -> st.setString(i + 1, a.toString()) }
            st.executeQuery().use { rs ->
                val row = object : SqlRow {
                    override fun int(index: Int) = rs.getInt(index + 1)
                    override fun string(index: Int): String = rs.getString(index + 1)
                }
                buildList { while (rs.next()) add(map(row)) }
            }
        }

    override fun close() = conn.close()
}
