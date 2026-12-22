package org.dbtools.room.ext

import androidx.room3.TransactionScope
import androidx.room3.Transactor
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.test.runTest
import okio.FileNotFoundException
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

/**
 * applySqlFile() against a real (in-memory) SQLite database, on both the [SQLiteConnection] and the [Transactor] forms
 * (the RoomDatabase form only hands its Transactor to the latter).
 */
class ApplySqlFileTest {
    private lateinit var connection: SQLiteConnection
    private lateinit var transactor: Transactor
    private val fileSystem = FakeFileSystem()
    private val sqlPath = "/diff.sql".toPath()

    @BeforeTest
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        connection.execSQL("CREATE TABLE item (id INTEGER PRIMARY KEY, title TEXT NOT NULL)")
        connection.execSQL("ALTER TABLE item ADD tempo INTEGER")
        transactor = ConnectionTransactor(connection)
    }

    @AfterTest
    fun tearDown() {
        connection.close()
        fileSystem.checkNoOpenFiles()
    }

    @Test
    fun `SQLiteConnection applySqlFile applies every statement`() = runTest {
        writeSql(VALID_SQL)

        val result = connection.applySqlFile(fileSystem, sqlPath)

        assertThat(result.isSuccess).isTrue()
        assertThat(connection.rowCount("item")).isEqualTo(2L)
    }

    @Test
    fun `SQLiteConnection applySqlFile returns the SQL error and rolls back the whole file`() = runTest {
        writeSql(DUPLICATE_COLUMN_SQL)

        val result = connection.applySqlFile(fileSystem, sqlPath)

        assertThat(result.exceptionOrNull()).isNotNull().isInstanceOf<SQLiteException>()
        assertThat(result.exceptionOrNull()?.message.orEmpty().contains("duplicate column name: tempo")).isTrue()
        assertThat(connection.rowCount("item")).isEqualTo(0L)
        assertThat(connection.inTransaction()).isFalse()
    }

    @Test
    fun `SQLiteConnection applySqlFile returns FileNotFoundException for a missing file`() = runTest {
        val result = connection.applySqlFile(fileSystem, sqlPath)

        assertThat(result.exceptionOrNull()).isNotNull().isInstanceOf<FileNotFoundException>()
    }

    @Test
    fun `Transactor applySqlFile applies every statement`() = runTest {
        writeSql(VALID_SQL)

        val result = transactor.applySqlFile(fileSystem, sqlPath)

        assertThat(result.isSuccess).isTrue()
        assertThat(connection.rowCount("item")).isEqualTo(2L)
    }

    @Test
    fun `Transactor applySqlFile returns the SQL error and rolls back the whole file`() = runTest {
        writeSql(DUPLICATE_COLUMN_SQL)

        val result = transactor.applySqlFile(fileSystem, sqlPath)

        assertThat(result.exceptionOrNull()).isNotNull().isInstanceOf<SQLiteException>()
        assertThat(connection.rowCount("item")).isEqualTo(0L)
        assertThat(connection.inTransaction()).isFalse()
    }

    @Test
    fun `Transactor applySqlFile returns FileNotFoundException for a missing file`() = runTest {
        val result = transactor.applySqlFile(fileSystem, sqlPath)

        assertThat(result.exceptionOrNull()).isNotNull().isInstanceOf<FileNotFoundException>()
    }

    private fun writeSql(sql: String) {
        fileSystem.write(sqlPath) { writeUtf8(sql) }
    }

    /** A [Transactor] over a single connection, with real BEGIN IMMEDIATE / COMMIT / ROLLBACK transactions. */
    private class ConnectionTransactor(private val connection: SQLiteConnection) : Transactor {
        override suspend fun <R> usePrepared(sql: String, block: suspend (SQLiteStatement) -> R): R =
            connection.prepare(sql).use { block(it) }

        override suspend fun <R> withTransaction(
            type: Transactor.SQLiteTransactionType,
            block: suspend TransactionScope<R>.() -> R
        ): R {
            connection.execSQL("BEGIN IMMEDIATE TRANSACTION")
            val scope = object : TransactionScope<R> {
                override suspend fun <T> usePrepared(sql: String, block: suspend (SQLiteStatement) -> T): T =
                    this@ConnectionTransactor.usePrepared(sql, block)

                override suspend fun <T> withNestedTransaction(block: suspend TransactionScope<T>.() -> T): T =
                    error("Nested transactions are not used by these tests")

                override suspend fun rollback(result: R): Nothing = error("rollback() is not used by these tests")
            }
            return runCatching { scope.block() }
                .onSuccess { connection.execSQL("COMMIT TRANSACTION") }
                .onFailure { connection.execSQL("ROLLBACK TRANSACTION") }
                .getOrThrow()
        }

        override suspend fun inTransaction(): Boolean = connection.inTransaction()
    }

    private companion object {
        const val VALID_SQL = "INSERT INTO item (id, title) VALUES (1, 'Hymns');\nINSERT INTO item (id, title) VALUES (2, 'Manual');\n"

        /** Like a content diff that adds a column the app already added: the INSERT before it must be rolled back. */
        const val DUPLICATE_COLUMN_SQL = "INSERT INTO item (id, title) VALUES (1, 'Hymns');\nALTER TABLE item ADD tempo INTEGER;\n"
    }
}
