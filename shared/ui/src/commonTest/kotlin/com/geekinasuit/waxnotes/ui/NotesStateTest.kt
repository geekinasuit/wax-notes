package com.geekinasuit.waxnotes.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class NotesStateTest {
  @Test
  fun startsEmpty() {
    assertEquals(emptyList(), notesState().notes)
  }

  @Test
  fun theNewestNoteComesFirst() {
    val state = notesState()
    state.capture("first")
    state.capture("second")
    assertEquals(listOf("second", "first"), state.notes.map { it.text })
  }

  @Test
  fun eachNoteHasItsOwnId() {
    val state = notesState()
    state.capture("same")
    state.capture("same")
    assertEquals(2, state.notes.map { it.id }.distinct().size)
  }

  @Test
  fun dropsSurroundingSpace() {
    val state = notesState()
    state.capture("  milk\neggs \n")
    assertEquals(listOf("milk\neggs"), state.notes.map { it.text })
  }

  @Test
  fun ignoresBlankText() {
    val state = notesState()
    for (blank in listOf("", " ", "\n\t")) state.capture(blank)
    assertEquals(emptyList(), state.notes)
  }
}
