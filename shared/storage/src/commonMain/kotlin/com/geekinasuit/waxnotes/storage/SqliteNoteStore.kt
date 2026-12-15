package com.geekinasuit.waxnotes.storage

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import com.geekinasuit.waxnotes.model.NoteId
import com.geekinasuit.waxnotes.model.NoteType

/**
 * A [NoteStore] in one SQLite database file. Open it with [open].
 *
 * Only one store may have a file open at a time: two could both create the schema, or both make a
 * peer id.
 */
class SqliteNoteStore private constructor(private val connection: SQLiteConnection) : NoteStore {

  override fun all(): List<StoredNote> =
    connection.prepare("$SELECT ORDER BY updated_at DESC, id").use { statement ->
      buildList { while (statement.step()) add(statement.toNote()) }
    }

  override fun get(id: NoteId): StoredNote? =
    connection.prepare("$SELECT WHERE id = ?").use { statement ->
      statement.bindText(1, id.hex)
      if (statement.step()) statement.toNote() else null
    }

  override fun put(note: StoredNote) {
    connection
      .prepare(
        "INSERT OR REPLACE INTO notes (id, type, created_at, updated_at, document) " +
          "VALUES (?, ?, ?, ?, ?)"
      )
      .use { statement ->
        statement.bindText(1, note.id.hex)
        statement.bindText(2, note.type.code)
        statement.bindLong(3, note.createdAt)
        statement.bindLong(4, note.updatedAt)
        statement.bindBlob(5, note.document)
        statement.step()
      }
  }

  override fun delete(id: NoteId) {
    connection.prepare("DELETE FROM notes WHERE id = ?").use { statement ->
      statement.bindText(1, id.hex)
      statement.step()
    }
  }

  override fun peerId(create: () -> ByteArray): ByteArray {
    connection.prepare("SELECT value FROM device WHERE key = '$PEER_ID'").use { statement ->
      if (statement.step()) return statement.getBlob(0)
    }
    val made = create()
    connection.prepare("INSERT INTO device (key, value) VALUES ('$PEER_ID', ?)").use { statement ->
      statement.bindBlob(1, made)
      statement.step()
    }
    return made
  }

  override fun close() = connection.close()

  companion object {
    /** The schema this code reads and writes, kept in SQLite's `user_version`. */
    private const val VERSION = 1

    private const val SELECT = "SELECT id, type, created_at, updated_at, document FROM notes"
    private const val PEER_ID = "peer_id"

    /**
     * Opens the database at [path] through [driver], creating or upgrading its schema.
     *
     * Fails if the database was written by a newer version of the app, whose schema this code
     * doesn't know.
     */
    fun open(driver: SQLiteDriver, path: String): SqliteNoteStore {
      val connection = driver.open(path)
      try {
        migrate(connection)
      } catch (failure: Throwable) {
        connection.close()
        throw failure
      }
      return SqliteNoteStore(connection)
    }

    private fun migrate(connection: SQLiteConnection) {
      val version = connection.prepare("PRAGMA user_version").use { it.step(); it.getLong(0) }
      check(version <= VERSION) {
        "the notes database is version $version, newer than this app's $VERSION"
      }
      if (version == 0L) {
        connection.execute("BEGIN")
        connection.execute(
          "CREATE TABLE notes (" +
            "id TEXT PRIMARY KEY NOT NULL, " +
            "type TEXT NOT NULL, " +
            "created_at INTEGER NOT NULL, " +
            "updated_at INTEGER NOT NULL, " +
            "document BLOB NOT NULL)"
        )
        connection.execute("CREATE TABLE device (key TEXT PRIMARY KEY NOT NULL, value BLOB NOT NULL)")
        connection.execute("PRAGMA user_version = $VERSION")
        connection.execute("COMMIT")
      }
    }

    private fun SQLiteConnection.execute(sql: String) {
      prepare(sql).use { it.step() }
    }

    private fun SQLiteStatement.toNote() =
      StoredNote(
        id = NoteId(getText(0)),
        type = noteType(getText(1)),
        createdAt = getLong(2),
        updatedAt = getLong(3),
        document = getBlob(4),
      )

    /**
     * How a note's type is written in the database. Never change one already used. Adding one
     * raises [VERSION], so that an older app refuses the database instead of failing on a row.
     */
    private val NoteType.code: String
      get() =
        when (this) {
          NoteType.TEXT -> "text"
        }

    private fun noteType(code: String): NoteType =
      NoteType.entries.firstOrNull { it.code == code }
        ?: error("a stored note has the unknown type \"$code\"")
  }
}
