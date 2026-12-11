package com.geekinasuit.waxnotes.android

import android.app.Application
import com.geekinasuit.waxnotes.model.NoteId
import com.geekinasuit.waxnotes.ui.NotesState
import java.security.SecureRandom

/** Holds the notes, so that they outlive an activity: turning the phone makes a new one. */
class WaxNotes : Application() {
  private val random = SecureRandom()

  val notes = NotesState(newId = { NoteId(ByteArray(32).also(random::nextBytes).toHexString()) })
}
