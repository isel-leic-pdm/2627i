package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.collection.games.parts.PlayStateChip
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus.State
import isel.dei.pdm.demos.gamevault.ui.common.ContentDialog
import isel.dei.pdm.demos.gamevault.ui.common.DialogLayout
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme

/**
 * The dialog through which the user changes the play state of a game, choosing one of the
 * [selectableStates], each displayed as its chip (see [PlayStateChip]) along with what it means.
 * The current state starts selected, and the selection can be saved once it differs from it.
 *
 * NONE (i.e. not categorized yet) cannot be chosen: once categorized, games are not
 * uncategorized. Choosing FINISHED for a game that was never finished also registers an undated
 * completed run (see [isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus.updateState]),
 * which the user is told about.
 *
 * The dialog only emits the user's intents. What it displays is [ChangePlayStatusDialogContent],
 * displayed in a dialog window (see [ContentDialog]), the dialog keeping the selection, which
 * survives configuration changes.
 *
 * @param currentState The game's current play state.
 * @param isFinished Whether the game was finished at least once.
 * @param onSave Callback invoked when the user saves the selection, with the selected state.
 * @param onDismiss Callback invoked when the user cancels the change.
 * @param modifier Modifier to be applied to the dialog's content.
 */
@Composable
fun ChangePlayStatusDialog(
    currentState: State,
    isFinished: Boolean,
    onSave: (State) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selected by rememberSaveable { mutableStateOf(currentState) }

    ContentDialog(onDismissRequest = onDismiss) {
        ChangePlayStatusDialogContent(
            selected = selected,
            currentState = currentState,
            isFinished = isFinished,
            onSelect = { selected = it },
            onSave = { onSave(selected) },
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

/**
 * What [ChangePlayStatusDialog] displays, without its window, so that it can be previewed (see
 * [ContentDialog]), given the selected state: the [selectableStates], as a group of radio
 * options, which scroll if they do not fit.
 *
 * @param selected The selected state.
 * @param currentState The game's current play state, which the selection must differ from to be
 * saved.
 * @param isFinished Whether the game was finished at least once. If not, the FINISHED option
 * tells that choosing it registers an undated completed run.
 * @param onSelect Callback invoked when the user selects a state.
 * @param onSave Callback invoked when the user saves the selection.
 * @param onDismiss Callback invoked when the user cancels the change.
 * @param modifier Modifier to be applied to the content.
 */
@Composable
fun ChangePlayStatusDialogContent(
    selected: State,
    currentState: State,
    isFinished: Boolean,
    onSelect: (State) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    DialogLayout(
        title = { Text(text = stringResource(R.string.game_details_play_status_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState())
            ) {
                selectableStates.forEach { state ->
                    StateOption(
                        state = state,
                        isSelected = state == selected,
                        hint = if (state == State.FINISHED && !isFinished) {
                            stringResource(R.string.game_details_play_status_dialog_finished_hint)
                        } else null,
                        onSelect = { onSelect(state) }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(ChangePlayStatusDialogTestTags.CANCEL_BUTTON)
            ) {
                Text(text = stringResource(R.string.game_details_play_status_dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = selected != currentState,
                modifier = Modifier.testTag(ChangePlayStatusDialogTestTags.SAVE_BUTTON)
            ) {
                Text(text = stringResource(R.string.game_details_play_status_dialog_save))
            }
        },
        modifier = modifier.testTag(ChangePlayStatusDialogTestTags.DIALOG)
    )
}

/**
 * An option of the dialog: the radio button, next to the state's chip, above what it means and
 * the given [hint], if any. The whole row is selectable.
 */
@Composable
private fun StateOption(
    state: State,
    isSelected: Boolean,
    hint: String?,
    onSelect: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp)
            .testTag(ChangePlayStatusDialogTestTags.option(state))
    ) {
        // The row is the selectable element, so the button does not handle clicks itself
        RadioButton(selected = isSelected, onClick = null)
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(start = 12.dp)
        ) {
            PlayStateChip(state = state)
            Text(
                text = stringResource(state.descriptionResId()),
                style = MaterialTheme.typography.bodyMedium
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(ChangePlayStatusDialogTestTags.FINISHED_HINT)
                )
            }
        }
    }
}

/**
 * The states the user can choose, in the order they are displayed: all but NONE, which stands for
 * games not categorized yet.
 */
private val selectableStates: List<State> = State.entries.filter { it != State.NONE }

/**
 * What each state means, as told to the user.
 */
@StringRes
private fun State.descriptionResId(): Int =
    when (this) {
        State.NONE -> R.string.game_details_play_status_dialog_none
        State.BACKLOG -> R.string.game_details_play_status_dialog_backlog
        State.PLAYING -> R.string.game_details_play_status_dialog_playing
        State.PAUSED -> R.string.game_details_play_status_dialog_paused
        State.FINISHED -> R.string.game_details_play_status_dialog_finished
        State.DROPPED -> R.string.game_details_play_status_dialog_dropped
    }

// Testing & preview utilities

object ChangePlayStatusDialogTestTags {
    const val DIALOG = "ChangePlayStatusDialog"
    const val FINISHED_HINT = "ChangePlayStatusDialogFinishedHint"
    const val CANCEL_BUTTON = "ChangePlayStatusDialogCancelButton"
    const val SAVE_BUTTON = "ChangePlayStatusDialogSaveButton"

    /**
     * The tag of the option of the given state.
     */
    fun option(state: State): String = "ChangePlayStatusDialogOption${state.name}"
}

@Suppress("Unused")
class ChangePlayStatusDialogPreviews {

    @Composable
    private fun PreviewOf(selected: State, currentState: State, isFinished: Boolean) {
        DemoGameVaultTheme {
            ChangePlayStatusDialogContent(
                selected = selected,
                currentState = currentState,
                isFinished = isFinished,
                onSelect = { },
                onSave = { },
                onDismiss = { }
            )
        }
    }

    @Preview(name = "Unchanged")
    @Composable
    fun UnchangedPreview() =
        PreviewOf(selected = State.BACKLOG, currentState = State.BACKLOG, isFinished = true)

    @Preview(name = "Never finished, finishing selected")
    @Composable
    fun FinishingPreview() =
        PreviewOf(selected = State.FINISHED, currentState = State.PLAYING, isFinished = false)
}
