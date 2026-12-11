package com.geekinasuit.waxnotes.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geekinasuit.waxnotes.model.Note

/** The app's main screen: a grid of notes above a bar that captures a new one. */
@Composable
fun NotesScreen(state: NotesState) {
  val grid = rememberLazyGridState()
  MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
    Surface(Modifier.fillMaxSize()) {
      Column(Modifier.safeDrawingPadding()) {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(160.dp),
          state = grid,
          contentPadding = PaddingValues(8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
          items(state.notes, key = { it.id.hex }) { NoteCard(it) }
        }
        CaptureBar(
          onCapture = {
            state.capture(it)
            // Otherwise the grid stays on the cards it shows now, with the new one above them.
            grid.requestScrollToItem(0)
          }
        )
      }
    }
  }
}

@Composable
private fun NoteCard(note: Note) {
  OutlinedCard(Modifier.fillMaxWidth()) {
    Text(
      note.text,
      maxLines = 8,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(12.dp),
    )
  }
}

@Composable
private fun CaptureBar(onCapture: (String) -> Unit) {
  var draft by rememberSaveable { mutableStateOf("") }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.padding(8.dp),
  ) {
    OutlinedTextField(
      value = draft,
      onValueChange = { draft = it },
      placeholder = { Text("Take a note") },
      maxLines = 4,
      modifier = Modifier.weight(1f),
    )
    Button(
      enabled = draft.isNotBlank(),
      onClick = {
        onCapture(draft)
        draft = ""
      },
    ) {
      Text("Add")
    }
  }
}
