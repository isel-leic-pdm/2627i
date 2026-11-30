package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayTime
import isel.dei.pdm.demos.gamevault.ui.common.ContentDialog
import isel.dei.pdm.demos.gamevault.ui.common.DialogLayout
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme

/**
 * The dialog through which the user corrects the total time spent playing a game (e.g. after
 * forgetting to start a session, or to register the time played before adopting the app), in
 * hours and minutes, starting from the current one.
 *
 * Only digits are accepted, and an empty field counts as zero. The minutes must be below 60, the
 * time not being saved otherwise. What was typed survives configuration changes.
 *
 * The dialog only emits the user's intents. What it displays is [EditPlayTimeDialogContent],
 * displayed in a dialog window (see [ContentDialog]), the dialog keeping what was typed.
 *
 * @param playTime The current time spent playing, with which the dialog starts.
 * @param onSave Callback invoked when the user saves the time, with the new total.
 * @param onDismiss Callback invoked when the user cancels the correction.
 * @param modifier Modifier to be applied to the dialog's content.
 */
@Composable
fun EditPlayTimeDialog(
    playTime: PlayTime,
    onSave: (PlayTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hours by rememberSaveable { mutableStateOf(playTime.hours.toString()) }
    var minutes by rememberSaveable { mutableStateOf(playTime.minutes.toString()) }

    ContentDialog(onDismissRequest = onDismiss) {
        EditPlayTimeDialogContent(
            hours = hours,
            minutes = minutes,
            onHoursChange = { hours = it },
            onMinutesChange = { minutes = it },
            onSave = onSave,
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

/**
 * What [EditPlayTimeDialog] displays, without its window, so that it can be previewed (see
 * [ContentDialog]), given what was typed in its fields. Only digits are accepted in them, up to
 * a maximum length.
 *
 * @param hours What was typed in the hours field.
 * @param minutes What was typed in the minutes field.
 * @param onHoursChange Callback invoked when the user types in the hours field.
 * @param onMinutesChange Callback invoked when the user types in the minutes field.
 * @param onSave Callback invoked when the user saves the time, with the typed total.
 * @param onDismiss Callback invoked when the user cancels the correction.
 * @param modifier Modifier to be applied to the content.
 */
@Composable
fun EditPlayTimeDialogContent(
    hours: String,
    minutes: String,
    onHoursChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onSave: (PlayTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val areMinutesValid = minutes.toWholeNumber() < MINUTES_PER_HOUR

    DialogLayout(
        title = { Text(text = stringResource(R.string.game_details_play_time_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = stringResource(R.string.game_details_play_time_dialog_message))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    NumberField(
                        value = hours,
                        onValueChange = onHoursChange,
                        label = stringResource(R.string.game_details_play_time_dialog_hours),
                        maxDigits = MAX_HOURS_DIGITS,
                        imeAction = ImeAction.Next,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(EditPlayTimeDialogTestTags.HOURS_FIELD)
                    )
                    NumberField(
                        value = minutes,
                        onValueChange = onMinutesChange,
                        label = stringResource(R.string.game_details_play_time_dialog_minutes),
                        maxDigits = MAX_MINUTES_DIGITS,
                        imeAction = ImeAction.Done,
                        isError = !areMinutesValid,
                        supportingText = if (!areMinutesValid) {
                            {
                                Text(
                                    stringResource(
                                        R.string.game_details_play_time_dialog_minutes_error
                                    )
                                )
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(EditPlayTimeDialogTestTags.MINUTES_FIELD)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(EditPlayTimeDialogTestTags.CANCEL_BUTTON)
            ) {
                Text(text = stringResource(R.string.game_details_play_time_dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(PlayTime(hours.toWholeNumber(), minutes.toWholeNumber()))
                },
                enabled = areMinutesValid,
                modifier = Modifier.testTag(EditPlayTimeDialogTestTags.SAVE_BUTTON)
            ) {
                Text(text = stringResource(R.string.game_details_play_time_dialog_save))
            }
        },
        modifier = modifier.testTag(EditPlayTimeDialogTestTags.DIALOG)
    )
}

/**
 * A field that only accepts up to [maxDigits] digits, with the numeric keyboard.
 */
@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxDigits: Int,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { typed ->
            if (typed.length <= maxDigits && typed.all { it.isDigit() })
                onValueChange(typed)
        },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = supportingText,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = imeAction
        ),
        modifier = modifier
    )
}

/**
 * The whole number typed in a field, which only accepts digits, an empty field counting as zero.
 */
private fun String.toWholeNumber(): Int = toIntOrNull() ?: 0

private const val MINUTES_PER_HOUR = 60

/**
 * The maximum number of digits of the hours, which bounds them well beyond any play time (and
 * below the largest [Int]).
 */
private const val MAX_HOURS_DIGITS = 5

private const val MAX_MINUTES_DIGITS = 2

// Testing & preview utilities

object EditPlayTimeDialogTestTags {
    const val DIALOG = "EditPlayTimeDialog"
    const val HOURS_FIELD = "EditPlayTimeDialogHoursField"
    const val MINUTES_FIELD = "EditPlayTimeDialogMinutesField"
    const val CANCEL_BUTTON = "EditPlayTimeDialogCancelButton"
    const val SAVE_BUTTON = "EditPlayTimeDialogSaveButton"
}

@Suppress("Unused")
class EditPlayTimeDialogPreviews {

    @Composable
    private fun PreviewOf(hours: String, minutes: String) {
        DemoGameVaultTheme {
            EditPlayTimeDialogContent(
                hours = hours,
                minutes = minutes,
                onHoursChange = { },
                onMinutesChange = { },
                onSave = { },
                onDismiss = { }
            )
        }
    }

    @Preview(name = "Editing the play time")
    @Composable
    fun EditingPreview() = PreviewOf(hours = "132", minutes = "45")

    @Preview(name = "Play time not recorded")
    @Composable
    fun NotRecordedPreview() = PreviewOf(hours = "0", minutes = "0")

    @Preview(name = "Invalid minutes")
    @Composable
    fun InvalidMinutesPreview() = PreviewOf(hours = "4", minutes = "75")
}
