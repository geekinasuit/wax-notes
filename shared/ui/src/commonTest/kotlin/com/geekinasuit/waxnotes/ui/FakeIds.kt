package com.geekinasuit.waxnotes.ui

import com.geekinasuit.waxnotes.model.NoteId

/** An empty [NotesState] whose note ids count up from one. */
fun notesState(): NotesState {
  var count = 0
  return NotesState(newId = { NoteId((++count).toString(16).padStart(64, '0')) })
}
