package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.domain.NonBlankString
import isel.dei.pdm.demos.gamevault.domain.collection.games.CollectionEntry.Companion.MAX_NOTES_LENGTH
import isel.dei.pdm.demos.gamevault.ui.common.FullScreenContentDialog
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme

/**
 * The full-screen dialog through which the user edits their notes about a game (e.g. where they
 * stopped), starting from the current ones. Notes are free text, so the dialog takes the whole
 * screen, giving room to the text along with the keyboard.
 *
 * Once the text changes, it can be saved, or discarded, both closing the dialog. Closing it
 * otherwise (through its close action or the system's back) also discards the changes. The text
 * has at most [MAX_NOTES_LENGTH] characters, longer text (e.g. pasted) being cut. What was typed
 * survives configuration changes.
 *
 * The dialog only emits the user's intents. What it displays is [EditNotesDialogContent],
 * displayed in a full-screen dialog window (see [FullScreenContentDialog]), the dialog keeping
 * what was typed.
 *
 * @param notes The current notes, or null if there are none.
 * @param onSave Callback invoked when the user saves the notes, with the typed text (blank text
 * meaning no notes).
 * @param onDismiss Callback invoked when the user closes the dialog without saving.
 * @param modifier Modifier to be applied to the dialog's content.
 */
@Composable
fun EditNotesDialog(
    notes: NonBlankString?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val original = notes?.value.orEmpty()
    var typed by rememberSaveable { mutableStateOf(original) }

    FullScreenContentDialog(onDismissRequest = onDismiss) {
        EditNotesDialogContent(
            notes = typed,
            isChanged = typed != original,
            onNotesChange = { typed = it },
            onSave = { onSave(typed) },
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

/**
 * What [EditNotesDialog] displays, without its window, so that it can be previewed (see
 * [FullScreenContentDialog]), given what was typed: an app bar, with the action that closes the
 * dialog, and those that discard and save the changes, above the text field, which takes the
 * remaining room, and is focused once displayed. The window insets (e.g. those of the system bars
 * and of the keyboard) are kept clear.
 *
 * @param notes The typed text.
 * @param isChanged Whether the typed text differs from the current notes, which enables saving
 * and discarding it.
 * @param onNotesChange Callback invoked when the user types, with the text cut to
 * [MAX_NOTES_LENGTH] characters.
 * @param onSave Callback invoked when the user saves the typed text.
 * @param onDismiss Callback invoked when the user discards the changes, or closes the dialog.
 * @param modifier Modifier to be applied to the content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditNotesDialogContent(
    notes: String,
    isChanged: Boolean,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.game_details_notes_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag(EditNotesDialogTestTags.CLOSE_BUTTON)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(
                                R.string.game_details_notes_dialog_close_description
                            )
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onDismiss,
                        enabled = isChanged,
                        modifier = Modifier.testTag(EditNotesDialogTestTags.DISCARD_BUTTON)
                    ) {
                        Text(stringResource(R.string.game_details_notes_dialog_discard))
                    }
                    TextButton(
                        onClick = onSave,
                        enabled = isChanged,
                        modifier = Modifier.testTag(EditNotesDialogTestTags.SAVE_BUTTON)
                    ) {
                        Text(stringResource(R.string.game_details_notes_dialog_save))
                    }
                }
            )
        },
        modifier = modifier.testTag(EditNotesDialogTestTags.DIALOG)
    ) { innerPadding ->
        OutlinedTextField(
            value = notes,
            onValueChange = { onNotesChange(it.take(MAX_NOTES_LENGTH)) },
            placeholder = { Text(stringResource(R.string.game_details_notes_dialog_placeholder)) },
            supportingText = {
                Text(
                    text = stringResource(
                        R.string.game_details_notes_dialog_length,
                        notes.length,
                        MAX_NOTES_LENGTH
                    ),
                    modifier = Modifier.testTag(EditNotesDialogTestTags.LENGTH)
                )
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                .focusRequester(focusRequester)
                .testTag(EditNotesDialogTestTags.FIELD)
        )
    }
}

// Testing & preview utilities

object EditNotesDialogTestTags {
    const val DIALOG = "EditNotesDialog"
    const val FIELD = "EditNotesDialogField"
    const val LENGTH = "EditNotesDialogLength"
    const val CLOSE_BUTTON = "EditNotesDialogCloseButton"
    const val DISCARD_BUTTON = "EditNotesDialogDiscardButton"
    const val SAVE_BUTTON = "EditNotesDialogSaveButton"
}

@Suppress("Unused")
class EditNotesDialogPreviews {

    @Composable
    private fun PreviewOf(notes: String, isChanged: Boolean) {
        DemoGameVaultTheme {
            EditNotesDialogContent(
                notes = notes,
                isChanged = isChanged,
                onNotesChange = { },
                onSave = { },
                onDismiss = { }
            )
        }
    }

    @Preview(showSystemUi = true, name = "Unchanged notes")
    @Composable
    fun UnchangedPreview() = PreviewOf(
        notes = "Stopped at Malenia. Next run: faith build.",
        isChanged = false
    )

    @Preview(showSystemUi = true, name = "Changed notes")
    @Composable
    fun ChangedPreview() = PreviewOf(
        notes = "Beat Malenia! Next run: faith build, with the Blasphemous Blade.",
        isChanged = true
    )

    @Preview(showSystemUi = true, name = "No notes yet")
    @Composable
    fun EmptyPreview() = PreviewOf(notes = "", isChanged = false)
}
