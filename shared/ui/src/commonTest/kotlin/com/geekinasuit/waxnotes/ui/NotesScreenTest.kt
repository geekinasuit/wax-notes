package com.geekinasuit.waxnotes.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NotesScreenTest {
  private fun ComposeUiTest.captureBar() = onNode(hasSetTextAction())

  private fun ComposeUiTest.addButton() = onNodeWithText("Add")

  private fun ComposeUiTest.grid() = onNode(hasScrollToIndexAction())

  @Test
  fun showsTheNotes() = runComposeUiTest {
    val state = notesState()
    state.capture("milk")
    state.capture("eggs")
    setContent { NotesScreen(state) }
    onNodeWithText("milk").assertIsDisplayed()
    onNodeWithText("eggs").assertIsDisplayed()
  }

  @Test
  fun capturingShowsTheNoteAndEmptiesTheBar() = runComposeUiTest {
    val state = notesState()
    setContent { NotesScreen(state) }
    captureBar().performTextInput("milk")
    addButton().performClick()

    assertEquals(listOf("milk"), state.notes.map { it.text })
    // Exactly one node says so: the card. Text left in the bar would be a second.
    onNodeWithText("milk").assertIsDisplayed()
    addButton().assertIsNotEnabled()
  }

  @Test
  fun blankTextCannotBeAdded() = runComposeUiTest {
    setContent { NotesScreen(notesState()) }
    addButton().assertIsNotEnabled()
    captureBar().performTextInput("  ")
    addButton().assertIsNotEnabled()
    captureBar().performTextInput("x")
    addButton().assertIsEnabled()
  }

  /** The grid keeps its place when a card is added above what is on screen, hiding the new one. */
  @Test
  fun aCapturedNoteIsScrolledIntoView() = runComposeUiTest {
    val state = notesState()
    repeat(200) { state.capture("old $it") }
    setContent { NotesScreen(state) }
    grid().performScrollToIndex(150)
    captureBar().performTextInput("newest")
    addButton().performClick()
    onNodeWithText("newest").assertIsDisplayed()
  }

  /** The grid can't push the bar off the screen. */
  @Test
  fun theBarStaysInViewBelowManyNotes() = runComposeUiTest {
    val state = notesState()
    repeat(200) { state.capture("note $it\n".repeat(20)) }
    setContent { NotesScreen(state) }
    captureBar().assertIsDisplayed()
    addButton().assertIsDisplayed()
  }
}
