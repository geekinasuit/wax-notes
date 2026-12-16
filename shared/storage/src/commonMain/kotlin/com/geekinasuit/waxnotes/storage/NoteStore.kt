package com.geekinasuit.waxnotes.storage

import com.geekinasuit.waxnotes.model.NoteId
import com.geekinasuit.waxnotes.model.NoteType

/**
 * Where this device keeps its notes.
 *
 * Calls block on storage, so the UI must not make them (brief §4). Not safe to call from two
 * threads at once.
 */
interface NoteStore : AutoCloseable {
  /** Every note, the most recently updated first; equal times in id order. */
  fun all(): List<StoredNote>

  fun get(id: NoteId): StoredNote?

  /** Stores [note], replacing any note with its id. */
  fun put(note: StoredNote)

  fun delete(id: NoteId)

  /**
   * This device's CRDT peer id: the one stored, or else what [create] returns, stored first.
   *
   * No two devices may share one, so it is never copied off the device.
   */
  fun peerId(create: () -> ByteArray): ByteArray
}

/**
 * A note as stored. Its [document] is the CRDT document's bytes, which storage doesn't read.
 *
 * Times are milliseconds since the Unix epoch.
 */
class StoredNote(
  val id: NoteId,
  val type: NoteType,
  val createdAt: Long,
  val updatedAt: Long,
  val document: ByteArray,
) {
  override fun equals(other: Any?): Boolean =
    other is StoredNote &&
      id == other.id &&
      type == other.type &&
      createdAt == other.createdAt &&
      updatedAt == other.updatedAt &&
      document.contentEquals(other.document)

  override fun hashCode(): Int =
    listOf(id, type, createdAt, updatedAt, document.contentHashCode()).hashCode()

  override fun toString(): String =
    "StoredNote(id=${id.hex}, type=$type, createdAt=$createdAt, updatedAt=$updatedAt, " +
      "document=${document.size} bytes)"
}
