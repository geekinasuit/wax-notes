package com.geekinasuit.waxnotes.ui

import androidx.compose.runtime.mutableStateListOf
import com.geekinasuit.waxnotes.model.Note
import com.geekinasuit.waxnotes.model.NoteId

/**
 * The notes on screen, held in memory only.
 *
 * @param newId makes an id for each new note, from a secure random source.
 */
class NotesState(private val newId: () -> NoteId) {
  private val held = mutableStateListOf<Note>()

  /** Newest first. */
  val notes: List<Note>
    get() = held

  /** Adds a note. Blank text adds none. */
  fun capture(text: String) {
    if (text.isNotBlank()) held.add(0, Note(newId(), text.trim()))
  }
}
