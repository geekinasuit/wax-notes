package com.geekinasuit.waxnotes.storage

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.geekinasuit.waxnotes.model.NoteId
import com.geekinasuit.waxnotes.model.NoteType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SqliteNoteStoreTest {
  private val driver = BundledSQLiteDriver()

  private fun note(id: Char, updatedAt: Long = 2, document: String = "doc $id") =
    StoredNote(
      id = NoteId(id.toString().repeat(64)),
      type = NoteType.TEXT,
      createdAt = 1,
      updatedAt = updatedAt,
      document = document.encodeToByteArray(),
    )

  /** A database file of its own, in the test's working directory, which Bazel discards. */
  private fun freshFile() = "notes-${Random.nextLong().toULong()}.db"

  @Test
  fun aNoteReadsBackAsItWasPut() {
    SqliteNoteStore.open(driver, MEMORY).use { store ->
      store.put(note('a'))

      assertEquals(note('a'), store.get(note('a').id))
    }
  }

  @Test
  fun puttingANoteAgainReplacesIt() {
    SqliteNoteStore.open(driver, MEMORY).use { store ->
      store.put(note('a'))
      store.put(note('a', updatedAt = 5, document = "edited"))

      assertEquals(listOf(note('a', updatedAt = 5, document = "edited")), store.all())
    }
  }

  @Test
  fun aDeletedNoteIsGone() {
    SqliteNoteStore.open(driver, MEMORY).use { store ->
      store.put(note('a'))
      store.put(note('b'))
      store.delete(note('a').id)

      assertNull(store.get(note('a').id))
      assertEquals(listOf(note('b')), store.all())
    }
  }

  @Test
  fun allListsTheMostRecentlyUpdatedFirst() {
    SqliteNoteStore.open(driver, MEMORY).use { store ->
      store.put(note('a', updatedAt = 3))
      store.put(note('b', updatedAt = 9))
      store.put(note('c', updatedAt = 3))

      assertEquals(
        listOf(note('b', updatedAt = 9), note('a', updatedAt = 3), note('c', updatedAt = 3)),
        store.all(),
      )
    }
  }

  @Test
  fun notesAndThePeerIdSurviveReopening() {
    val file = freshFile()
    val peer = byteArrayOf(1, 2, 3)
    SqliteNoteStore.open(driver, file).use { store ->
      store.put(note('a'))
      store.peerId { peer }
    }

    SqliteNoteStore.open(driver, file).use { store ->
      assertEquals(listOf(note('a')), store.all())
      assertContentEquals(peer, store.peerId { error("the peer id was made again") })
    }
  }

  @Test
  fun thePeerIdIsMadeOnce() {
    SqliteNoteStore.open(driver, MEMORY).use { store ->
      var made = 0
      val first = store.peerId { made++; byteArrayOf(7) }
      val second = store.peerId { made++; byteArrayOf(8) }

      assertEquals(1, made)
      assertContentEquals(first, second)
    }
  }

  @Test
  fun aDatabaseFromANewerAppIsRefused() {
    val file = freshFile()
    driver.open(file).use { connection ->
      connection.prepare("PRAGMA user_version = 99").use { it.step() }
    }

    val error = assertFailsWith<IllegalStateException> { SqliteNoteStore.open(driver, file) }
    assertEquals("the notes database is version 99, newer than this app's 1", error.message)
  }

  @Test
  fun aRefusedDatabaseIsClosed() {
    val file = freshFile()
    driver.open(file).use { connection ->
      connection.prepare("PRAGMA user_version = 99").use { it.step() }
    }
    val tracking = ClosingDriver(driver)

    assertFailsWith<IllegalStateException> { SqliteNoteStore.open(tracking, file) }
    assertEquals(true, tracking.closed)
  }

  /** Opens through [inner], and records whether the connection it opened was closed. */
  private class ClosingDriver(private val inner: SQLiteDriver) : SQLiteDriver {
    var closed = false

    override fun open(fileName: String): SQLiteConnection {
      val connection = inner.open(fileName)
      return object : SQLiteConnection by connection {
        override fun close() {
          closed = true
          connection.close()
        }
      }
    }
  }

  private companion object {
    const val MEMORY = ":memory:"
  }
}
