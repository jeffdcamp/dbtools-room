# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [12.0.0] - 2026-12-21

Major version: `applySqlFile()` and `runInTransaction()` changed their return types (see Changed).

### Changed
- **Breaking:** `applySqlFile()` (on `SQLiteConnection`, `Transactor`, and `RoomDatabase`) now returns `Result<Unit>` instead of
  `Boolean`. A failure holds the cause: `okio.FileNotFoundException` if the file does not exist, or the `SQLiteException`
  (or other exception) from the statement that failed. As before, all statements run in one transaction that is rolled back on
  failure. A `CancellationException` is rethrown, not returned. Callers that did `if (!applySqlFile(...))` no longer compile;
  use `applySqlFile(...).onFailure { e -> ... }` (or `isFailure`).
- **Breaking:** `SQLiteConnection.runInTransaction()` is now generic and returns `Result<T>` instead of `Boolean`: success holds
  the value the block returned, a failure holds the exception that caused the rollback. A `CancellationException` is rethrown
  (after the rollback), not returned. Callers that ignored the result still compile but must be rebuilt; callers that checked
  the `Boolean` use `isSuccess` / `onFailure { e -> ... }`. A failed transaction is now logged at warning level instead of info.
- Build: added ktlint (ktlint-gradle 15.0.1, ktlint 2.0.0) with the shared `.editorconfig`, which ktlint tasks download
  from the CDN to the project root (`downloadEditorConfig`; git ignored). `ktlintCheck` is part of `checkAll` and runs on CI. Existing
  code was reformatted with `ktlintFormat` (trailing commas removed, imports sorted, spacing); no change in behavior or
  public API.
- Kotlin 2.5.0
- Updated Gradle to 9.9.4
- Updated AGP to 9.5.3
- Updated kotlinx-serialization to 1.13.0
- Updated kotlinx-io to 0.9.3
- Updated kermit to 2.2.1
- Updated kotlinx-datetime to 0.9.0. Apps that use this library get kotlinx-datetime 0.9.0 with it. No change to this
  library's API, and code already compiled against 0.8.0 keeps working, but when an app recompiles:
  - APIs that were deprecation warnings in 0.8.0 are now compile errors: `kotlinx.datetime.Instant` and
    `kotlinx.datetime.Clock` (use `kotlin.time.Instant` / `kotlin.time.Clock`), `monthNumber` and `dayOfMonth` (use
    `month.number` and `day`), and `String.toLocalDate()` / `toLocalDateTime()` / `toLocalTime()` / `toInstant()` (use
    `LocalDate.parse()` and so on).
  - `TimeZone.currentSystemDefault()`, `TimeZone.of()` and `LocalDateTime.toInstant(timeZone)` are now deprecated
    (warnings).
  - `TimeZone.toString()` no longer returns only the id; use `TimeZone.id` when storing or sending a time zone.
  - See the [kotlinx-datetime 0.9.0 release notes](https://github.com/Kotlin/kotlinx-datetime/releases/tag/v0.9.0).

### Fixed
- `Transactor.applySqlFile()` and `RoomDatabase.applySqlFile()` threw when a statement failed (for example
  `duplicate column name`), even though they returned `Boolean`, so callers that checked for `false` crashed instead of
  handling the failure. `SQLiteConnection.applySqlFile()` returned `false` for the same failure and logged the cause only at
  info level. All three now return the failure the same way (see Changed).
- `SQLiteConnection.checkAndFixRoomIdentityHash()` (and the `SQLiteDriver` form) returned `true` ("hash changed") even when
  writing the new identity hash failed and was rolled back. It now returns `false` in that case.

## [11.0.0] - 2026-10-08

### Added

- `findTablesInfo()` - tables and views with their type and `CREATE` statement (`DatabaseTableInfo`), skipping SQLite/Room bookkeeping tables (`sqlite_*`, `room_master_table`, `android_metadata`, and the shadow tables behind FTS3/4/5 and R*Tree virtual tables) unless `includeInternalTables = true`. Sorted tables first, then views, by name ignoring case
- `findColumnsInfo()` - full column info (`DatabaseColumnInfo`: name, declared type, not-null, default, primary key position) via `pragma_table_info()` with the table name bound
- `rowCount()` - row count for a table or view, with the name safely quoted (throws `SQLiteException` if the table does not exist)
- All three on `SQLiteConnection`, `Transactor`, and `RoomDatabase`, and all support an attached `databaseName`
- `String.quoteSqlIdentifier()` - quote a table/column/schema name for use in SQL (SQLite cannot bind identifiers)
- `SQLiteStatement.getValue()` / `getValues()` - read a column (or whole row) as its SQLite storage class (`Long`, `Double`, `String`, `ByteArray`, or `null`); the reading counterpart to `bindArgs()`
- `columnExists()` / `alterTableIfColumnDoesNotExist()` take an optional `databaseName` for an attached database
- JVM tests against a real SQLite database (`sqlite-bundled` test dependency), covering both the `SQLiteConnection` and `Transactor` forms

### Changed

- **Breaking:** Raised Android `minSdk` to 26. Android 26 ships SQLite 3.18, which the new schema functions need (`pragma_table_info()` requires SQLite 3.16+); `columnExists()` / `alterTableIfColumnDoesNotExist()` would fail on Android 24/25 with the framework SQLite driver
- **Breaking:** `columnExists()` now uses `findColumnsInfo()`, binding the table name instead of building `PRAGMA table_info($tableName)`. Table names that need quoting (spaces, quotes) now work; a caller that passed a pre-quoted name (for example `` `item` ``) must pass it unquoted (otherwise `columnExists()` returns false and `alterTableIfColumnDoesNotExist()` runs its `ALTER` again).
- Kotlin 2.4.21
- Updated Gradle to 9.8.1

### Fixed

- `SQLiteConnection.mergeDatabase()` returned `false` (and called `onFailBlock`) after a successful merge, because it always ran `ROLLBACK` after `END TRANSACTION`. It now rolls back only when the merge fails
- `findTableNames()`, `findViewNames()`, `tableExists()` / `tablesExists()`, and `viewExists()` now quote the attached `databaseName` and escape `'` in table/view names, so names that need quoting work

## [10.2.1] - 2026-09-29

### Changed

- Room 3.0.3
- Updated Gradle to 9.8.0
- Updated AGP to 9.4.1


## [10.2.0] - 2026-09-08

### Changed

- Room 3.0.2
- Kotlin 2.4.20
- Updated Gradle to 9.7.1
- Updated AGP to 9.4.0
- Updated okio to 3.18.2
- Updated kermit to 2.2.0

## [10.1.1] - 2026-08-23

### Fixed

- `deleteDatabaseFiles`/`renameDatabaseFiles` now build sidecar file paths (`-journal`, `-shm`, `-wal`, `.lck`) from the full database path instead of just the file name, so the correct files are deleted/moved when the database lives in a subdirectory
- kotlinx-io `deleteDatabaseFiles` no longer fails when a sidecar file is missing (uses `mustExist = false`)

### Added

- Tests for filesystem extension functions (`okio-fakefilesystem` test dependency)

## [10.1.0] - 2026-08-21

### Added

- Support cross-compiling Apple (iOS/macOS) klibs on non-Mac (e.g. Linux CI) hosts for assembling/publishing all targets

### Changed

- Room 3.0.1
- Kotlin 2.4.10
- Updated Gradle to 9.7.0
- Updated AGP to 9.3.1
- Updated okio to 3.18.1
- Updated detekt to 2.0.0-alpha.6
- Updated kover to 0.9.9
- Updated versions plugin to 0.61.0 (`io.github.ben-manes.versions`)
- Raised Android `minSdk` to 24

## [10.0.0] - 2026-07-09

### Added

- Foojay toolchain resolver convention plugin
- Configured Gradle daemon to use Adoptium Java 25 toolchain

### Changed

- Room 3.0.0
- Updated Room `TypeConverter` to `ColumnTypeConverter` in `KotlinDateTimeTextConverter`
- Updated kotlinx-io to 0.9.1
- Updated Gradle to 9.6.1

## [10.0.0-rc01] - 2026-06-22

### Changed

- Room 3.0.0-rc01
- Updated other dependencies

## [10.0.0-alpha06] - 2026-06-09

### Changed

- Room 3.0.0-alpha06
- Kotlin 2.4.0
- Updated other dependencies

## [10.0.0-alpha04] - 2026-05-26

### Changed

- Room 3.0.0-alpha04
- Kotlin 2.3.21
- AGP 9.2.1
- Gradle 9.5.1
- Updated other dependencies

## [10.0.0-alpha03] - 2026-04-08

### Changed

- Room 3.0.0-alpha03 (migrated from `androidx.room` to `androidx.room3`)
- Renamed `Transactor.execSQL()` to `Transactor.executeSQL()`
- Removed iosX64 and macosX64 targets
- Kotlin 2.3.20
- Updated other dependencies

## [9.4.0] - 2026-01-15

### Changed

- Added RoomDatabase.withImmediateTransaction { }
- Kotlin 2.3.0
- Updated other dependencies

## [9.3.5] - 2025-11-19

### Changed

- Room 2.8.4
- Updated Gradle to 9.2.1

## [9.3.4] - 2025-11-04

### Changed

- Removed resetRoom from SQLiteConnection.alterTableIfColumnDoesNotExist(...)
- Updated Gradle to 9.2.0

## [9.3.3] - 2025-10-23

### Changed

- Room 2.8.3
- Fixed issues with Transactor tablesExists(xxx), viewExists(xxx), and getDatabaseVersion()
- Other version updates

## [9.3.2] - 2025-10-12

### Changed

- Room 2.8.2
- Other version updates

## [9.3.1] - 2025-09-12

### Added

- Added DatabaseProvider

### Changed

- Changed locks to use automicfu


## [9.3.0] - 2025-09-11

### Changed

- Room 2.8.0 support
- AGP 8.13.0
- Simplified KotlinDateTimeTextConverter

## [9.2.5] - 2025-08-11

### Changed

- Changed applySqlFile() and parseAndExecuteSqlStatements() to be suspend functions

## [9.2.4] - 2025-08-09

### Added

- Added RoomDatabase.getDatabaseFilename()

### Changed

- Changed RoomDatabaseRepository to support generic key types
- Fixed issues with getAttachedDatabases()


## [9.2.3] - 2025-08-06

### Changed

- Simplified RoomDatabaseRepository and improved thread safety
- AGP 8.12.0 
- OKIO 3.16.0

## [9.2.2] - 2025-08-04

### Changed

- Improved checkAndFixRoomIdentityHash() to identify if the hash code was changed
- Gradle 9.0.0

## [9.2.1] - 2025-07-31

### Changed

- Removed checkAndFixRoomIdentityHash() from TransactorExt and RoomDatabaseExt
- Added SQLiteDriver.validateDatabase()
- Added extension functions for kotlinx.io Filesystem

## [9.2.0] - 2025-07-31

### Added

- Added extension functions for Room Transactor
- Added SQLiteStatement.bindArgs()
- Added extension functions for kotlinx.io Filesystem

## [9.1.1] - 2025-07-11

### Changed

- Changed publishing to use vanniktech publishing plugin
- Updated versions


## [9.1.0] - 2025-06-30

### Changed

- Kotlin 2.2.0
- Kotlin Date-Time 1.7.0 (changed kotlinx.datetime.Instant to kotlin.time.Instant)
- Room 2.7.2


## [9.0.9] - 2025-04-30

### Changed

- Room 2.7.1
- 


## [9.0.8] - 2025-04-12

### Changed

- Changed Android Gradle Library Plugin to "com.android.kotlin.multiplatform.library"

## [9.0.7] - 2025-04-10

### Changed

- Room 2.7.0

## [9.0.6] - 2025-03-13

### Changed

- Room 2.7.0-rc03
- Kotlin 2.1.20


## [9.0.5] - 2025-03-13

### Changed

- Room 2.7.0-rc02


## [9.0.4] - 2025-02-27

### Changed

- Room 2.7.0-rc01


## [9.0.3] - 2025-02-20

### Changed

- Room 2.7.0-beta01


## [9.0.2] - 2025-02-04

### Changed

- Room 2.7.0-alpha13

## [9.0.1] - 2024-12-22

### Changed

- Room 2.7.0-alpha12
- Kotlin 2.1.0
- Coroutines 1.10.1


## [9.0.0] - 2024-11-27

### Changed

- Changed dbtools-room to fully support Room KMP (https://developer.android.com/training/data-storage/room/room-kmp-migration)
- Room 2.7.0-alpha11
- Added SqliteConnection extensions
- Added SQLiteStatement extensions
- Added Kotlin date-time TypeConverters
- Added Filesystem utilities
- Added RoomDatabaseRepository

### Removed

- Removed all Room code associated with Support SQLite
- Removed JDBC libraries (jdbc, jdbc-tes)
- Remove sqlite-android

## [8.3.0] - 2023-10-18

### Changed

- Room 2.6.1
- Kotlin 1.9.20
- Updated versions

## [8.2.0] - 2023-10-18

### Changed

- Room 2.6.0
- Updated versions

Version 8.2.0-rc01 *(2023-09)*
-------------------------
* Room 2.6.0-rc01
* Updated versions

Version 8.2.0-beta01 *(2023-09)*
-------------------------
* Room 2.6.0-beta01
* Kotlin 1.9.10
* Changed Timber > Logger 
* Support for xerial 3.43.0.0 / fixed JdbcSQLiteStatement.executeInsert() to no longer use generatedKeys

Version 8.2.0-alpha02 *(2023-06)*
-------------------------
* Room 2.6.0-alpha02
* Kotlin 1.8.21
* Updated documentation
* Updated other project dependencies (AGP 8.0.2/Gradle 8.1.1/Java 17/etc)

Version 8.1.0 *(2023-03)*
-------------------------
* Added proguard rules for R8
* Kotlin 1.8.10

Version 8.0.0 *(2023-01)*
-------------------------
* Room 2.5.0

Version 8.0.0-rc01 *(2022-12)*
-------------------------
* Room 2.5.0-rc01

Version 8.0.0-beta02 *(2022-11)*
-------------------------
* Room 2.5.0-beta02

Version 8.0.0-beta01 *(2022-10)*
-------------------------
* Room 2.5.0-beta01

Version 8.0.0-alpha02 *(2022-09)*
-------------------------
* Room 2.5.0-alpha03

Version 8.0.0-alpha01 *(2022-06)*
-------------------------
* Initial support for Room 2.5.0-alpha02

Version 7.1.0 *(2022-05)*
-------------------------
* Fix for isDatabaseIntegrityOk() to call prepareStatement
* Updated publishing in build.gradle.kts
* Kotlin 1.6.21

NOTE: If using "dbtools-room-jdbc-test", migrating to 7.1.0 will require you to add "dbtools-room-jdbc" dependency 

Version 7.0.1 *(2022-01)*
-------------------------
* Added Room 2.4.1

Version 7.0.0 *(2022-01)*
-------------------------
* Added Room 2.4.0
* Kotlin 1.6.10

Version 7.0.0-beta04 *(2021-12)*
-------------------------
* Added Room 2.4.0-rc01
* Kotlin 1.6
* Improved LoggingQueryCallback to better support ? in args

Version 7.0.0-beta03 *(2021-11)*
-------------------------
* Added RoomDatabaseExtension enableJdbcTransactionSupport 

Version 7.0.0-beta02 *(2021-10)*
-------------------------
* Added CursorExt.kt (Set of extension functions on Cursor to make it simpler to get and test data)

Version 7.0.0-beta01 *(2021-10)*
-------------------------
* Room 2.4.0-beta01

Version 7.0.0-alpha02 *(2021-09)*
-------------------------
* Added coded to fix/prevent issues with leading newline characters in DatabaseViewQuery.viewQuery
* Added unit tests to core JDBC library
* Added ability to disable JDBC transactions (known issue as of Room 2.4.0 - bulk insert needs to be fixed (because inserts get put into multiple threads, this sometimes causes the jdbc driver to throw: "database in auto-commit mode"))

Version 7.0.0-alpha01 *(2021-09)*
-------------------------
* Room 2.4.0-alpha04
* Improved logging when database corruption occurs

Version 6.1.0 *(2021-05)*
-------------------------
* Changed validateDatabaseFile(...) to use Room isDatabaseIntegrityOk()
* Added LoggingCallback - from hansenji

Version 6.0.0 *(2021-04)*
-------------------------
* Room 2.3.0

Version 6.0.0-rc01 *(2021-03)*
-------------------------
* Room 2.3.0-rc01

Version 6.0.0-beta03 *(2021-03)*
-------------------------
* Room 2.3.0-beta03
* Kotlin 1.4.31

Version 6.0.0-beta01 *(2021-01)*
-------------------------
* Room 2.3.0-beta01
* Added the ability to test Room migrations in JUnit tests (added RoomDatabaseMigrationExtension and BaseMigrationTest)
* Added LoggingQueryCallback (simple sql logger to support new Room 2.3.0 QueryCallback)

Version 5.8.0 *(2020-09)*
-------------------------
* Added AndroidSQLiteDatabase to support extended database functionality on default Android databases (AndroidSQLiteOpenHelperFactory onDatabaseConfigureBlock)

Version 5.7.2 *(2020-09)*
-------------------------
* Bug fixes

Version 5.7.1 *(2020-06)*
-------------------------
* Changed parameters from "application: Application" to "context: Context" to better support JetPack Android Hilt

Version 5.6.1 *(2020-05)*
-------------------------
* Changed dependency Xerial dependency to be compileOnly (to allow substitution of different jdbc driver... each app will need to include Xerial or other jdbc library in their projects)

Version 5.6.0 *(2020-03)*
-------------------------
* Improved view create/drop functions and extension functions
* Added support for dropping ALL views from a database

Version 5.5.3 *(2020-03)*
-------------------------
* Room 2.2.5
* Kotlin 1.3.70

Version 5.5.2 *(2020-01)*
-------------------------
* Minor patch for SqliteOrg databases (contributed by hansenji)

Version 5.5.1 *(2020-01)*
-------------------------
* Room 2.2.3
* Improved database validation checks (contributed by hansenji)

Version 5.4.0 *(2019-12)*
-------------------------
* Room 2.2.2
* Added table exist check to SQLiteDatabase.alterTableIfColumnDoesNotExist(...)

Version 5.3.0 *(2019-10)*
-------------------------
* Added RoomFlow.toFlow(...) - get notified when specific table changes happen

Version 5.2.1 *(2019-10)*
-------------------------
* Room 2.2.1

Version 5.2.0 *(2019-10)*
-------------------------
* Room 2.2.0
* Remove cancelling job in `toLiveData` since a race condition can cancel all jobs (contributed by hansenji)
* Changed default coroutine dispatchers to Dispatchers.IO

Version 5.0.1 *(2019-09)*
-------------------------
* Fixed issue with alterTableIfColumnDoesNotExist(...)

Version 5.0.0 *(2019-09)*
-------------------------
* Room 2.2.0-rc01
* Added tableNameMap parameter to MergeDatabaseUtil.mergeDatabase(...)
* Improved checkAndFixRoomIdentityHash() to work better with Room 2.2.0
* Removed deprecated functions

Version 4.9.6 *(2019-07)*
-------------------------
* Minor fix to JdbcSQLiteOpenHelper

Version 4.9.5 *(2019-07)*
-------------------------
* Fixed missing dependencies
* Minor bug fixes
* Updated versions

Version 4.9.4 *(2019-06)*
-------------------------
* Room 2.1.0

Version 4.9.3 *(2019-06)*
-------------------------
* Added SupportSQLiteDatabase.runInTransaction
* Added SupportSQLiteDatabase.withTransaction (support suspend)
* AGP 3.5.0-beta04

Version 4.9.1 *(2019-06)*
-------------------------
* Room 2.1.0-rc01
* AGP 3.5.0-beta03

Version 4.9.0 *(2019-05)*
-------------------------
* Room 2.1.0-beta01
* AGP 3.5.0-beta01

Version 4.8.0 *(2019-04)*
-------------------------
* Room 2.1.0-alpha07
* Coroutines 1.2.1

Version 4.7.1 *(2019-04)*
-------------------------
* Kotlin 1.3.31 and other minor version updates
* Minor fix when deleting or renaming database files 

Version 4.7.0 *(2019-03)*
-------------------------
* Room 2.1.0-alpha06

Version 4.6.0 *(2019-03)*
-------------------------
* Room 2.1.0-alpha05
* Kotlin 1.3.21
* Deprecated RoomDatabaseExt.runInTransactionSuspend(block) (replaced with room-ktx withTransaction(block))

Version 4.5.0 *(2019-01)*
-------------------------
* Room 2.1.0-alpha04
* Added RoomDatabaseExt.runInTransactionSuspend(block) (suspend function support)
* Kotlin 1.3.20
* Coroutines 1.1.1

Version 4.4.0 *(2019-01)*
-------------------------
* Added DatabaseUtil.checkAndFixRoomIdentityHash(...), findRoomIdentityHash(...), tableExists(...)

Version 4.3.0 *(2018-12)*
-------------------------
* Added JdbcDatabaseUtil.alterTableIfColumnDoesNotExist(...), columnExists(...), resetRoom(...)
* Added password support to JdbcSQLiteOpenHelper
* Added onDatabaseConfigureBlock support to JdbcSQLiteOpenHelper

Version 4.2.0 *(2018-12)*
-------------------------
* Added DatabaseUtil.alterTableIfColumnDoesNotExist(...), columnExists(...), resetRoom(...)
* Added SQLiteDatabase and SqliteOrgDatabaseUtil .alterTableIfColumnDoesNotExist(...), columnExists(...), resetRoom(...)
* Room 2.1.0-alpha03
* Kotlin 1.3.11

Version 4.1.0 *(2018-11)*
-------------------------
* Initial support for Room Views (added DatabaseUtil / CloseableDatabaseWrapper / CloseableDatabaseWrapperRepository functions to create/drop/update views)
* Room 2.1.0-alpha02
* Kotlin 1.3.10
* Coroutines 1.0.1

Version 4.0.0 *(2018-10)*
-------------------------
* Kotlin 1.3.0
* Coroutines 1.0.0

Version 3.3.4 *(2018-10)*
-------------------------
* CloseableDatabaseWrapperRepository.closeDatabase() returns true/false if a database is removed

Version 3.3.0 *(2018-10)*
-------------------------
* Removed CloseableDatabaseWrapperRepository.getDatabaseOrNull()
* Changed CloseableDatabaseWrapperRepository.getDatabase() to return null instead of throwing an exception

Version 3.2.0 *(2018-10)*
-------------------------
* Added CloseableDatabaseWrapperRepository.getDatabaseOrNull()
* Room 2.0.0

Version 3.1.0 *(2018-09)*
-------------------------
* Fixed RoomDatabaseExt attach / detach
* Added RoomDatabaseExt.getAttachedDatabases()  getSqliteVersion(), getVersion(), findTableRowCount(tableName)
* Added SupportSQLiteDatabaseExt.getAttachedDatabases()

Version 3.0.0 *(2018-09)*
-------------------------
* AndroidX / SDK 28

Version 2.5.2 *(2018-09)*
-------------------------
* Fixed RoomDatabaseExt applySqlFile(...) to handle comments generated by sqldiff

Version 2.5.1 *(2018-09)*
-------------------------
* Fixed RoomLiveData to not getData() if there are no observers

Version 2.5.0 *(2018-08)*
-------------------------
* Improved support to configure a Room database with custom extensions (onDatabaseConfigureBlock)

Version 2.4.0 *(2018-07)*
-------------------------
* Apply SQL text files to a database (such as a sql diff file)
* Added ability to validate a database prior to connecting it to Room

Version 2.3.1 *(2018-06)*
-------------------------
* Added support for sqlite extensions (when using SqliteOrg database)
* Added RoomDatabase.tableExists(...) and SupportSQLiteDatabase.tableExists(...)

Version 2.2.0 *(2018-06)*
-------------------------
* Added ability to merge databases (MergeDatabaseUtil)
* Added RoomDatabase Kotlin extensions (RoomDatabaseExt)
* Added SupportSQLiteDatabase Kotlin extensions (SupportSQLiteDatabaseExt)

Version 2.1.0 *(2018-06)*
-------------------------
* Room 1.1.1
* Updated other project versions

Version 2.0.0 *(2018-05)*
-------------------------
* Added RoomLiveData.toLiveData(...)
* ClosableDatabaseManager to ClosableDatabaseWrapper
* Added ClosableDatabaseWrapperRepository
* Added DatabaseUtil: validateDatabase(...), deleteDatabaseFiles(...), renameDatabaseFiles(...)
* Create helper to run migration unit tests locally in the JVM
* Removed DynamicQueryDao
* Room 1.1.0

Version 1.5.4 *(2018-05)*
-------------------------
* Room 1.1.0-rc1

Version 1.5.3 *(2018-03)*
-------------------------
* Room 1.1.0-beta1
* Lifecycle 1.1.1

Version 1.5.2 *(2018-03)*
-------------------------
* Improvements to JdbcSqliteDatabase to for testing
* Fixed JdbcSqliteDatabase.getType(...)

Version 1.5.0 *(2018-03)*
-------------------------
* Room 1.1.0-alpha3
* Lifecycle 1.1.0
* Removed conflicting BuildConfig (with dbtools-android)
* Support Library 27.1.0

Version 1.3.3 *(2018-01)*
-------------------------
* Fix for issue #5 JdbcMemoryCursor doesn't support nullable fields
* Updated dependency versions

Version 1.2.0 *(2017-12)*
-------------------------
* Added Support for swapping databases using new CloseableDatabaseManager (https://issuetracker.google.com/issues/64681453)
* Support Library 27.0.2
* Kotlin 1.2.0
* Changed Kotlin Standard Library to kotlin-stdlib-jdk7

Version 1.1.0 *(2017-11)*
-------------------------
* Room 1.0.0
* Android SDK 27 / Support Library 27.0.0
* Kotlin 1.1.51

Version 1.0.7 *(2017-09)*
-------------------------
* Room 1.0.0-beta1

Version 1.0.6 *(2017-09)*
-------------------------
* Room 1.0.0-alpha9-1

Version 1.0.5 *(2017-09)*
-------------------------
* Room 1.0.0-alpha9

Version 1.0.4 *(2017-08)*
---------------------------
* Room 1.0.0-alpha8

Version 1.0.3 *(2017-07)*
---------------------------
* Added the ability to supply custom sqlite library loader
* Room 1.0.0-alpha7

Version 1.0.2 *(2017-07)*
---------------------------
* Added Dynamic Query support (contributed by hansenji)
* Room 1.0.0-alpha6


Version 1.0.1 *(2017-07)*
---------------------------
* Added JDBC Room support (contributed by hansenji)
* Room 1.0.0-alpha5


Version 1.0.0 *(2017-07)*
---------------------------
* Initial Release


