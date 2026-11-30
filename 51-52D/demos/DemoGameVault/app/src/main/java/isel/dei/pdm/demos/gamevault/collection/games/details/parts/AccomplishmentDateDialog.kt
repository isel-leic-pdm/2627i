package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.domain.collection.games.CollectionEntry
import isel.dei.pdm.demos.gamevault.ui.common.ContentDialog
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The accomplishments whose date is registered through [AccomplishmentDateDialog].
 */
enum class AccomplishmentKind {
    /** A completed run, which is added. */
    RUN,

    /** The platinum, which is registered, or whose date is edited, if already registered. */
    PLATINUM
}

/**
 * The dialog through which the user tells when an accomplishment of the given [kind] happened in
 * the game of the given [entry]: picked on a calendar, or unknown (e.g. a run completed before the
 * user adopted the app).
 *
 * Only valid dates can be picked (see [CollectionEntry.isValidAccomplishmentDate]): not after
 * [today], nor before the game's release date, if known. New accomplishments start on today, the
 * usual case being that the user just achieved them, whereas editing the platinum starts on its
 * date (or unknown). If no date is valid (i.e. the game was not released yet), the date can only be
 * unknown. When editing, the date can only be saved once changed.
 *
 * Accomplishments that change the play status in other ways are told about: the first completed
 * run finishes the game, and so does the platinum, as it also registers a run (see
 * [isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus.addPlatinum]).
 *
 * The dialog only emits the user's intents. What it displays is [AccomplishmentDateDialogContent],
 * displayed in a dialog window (see [ContentDialog]), the dialog keeping the picker's state, which
 * survives configuration changes.
 *
 * @param kind The kind of accomplishment.
 * @param entry The game's entry.
 * @param today The current date, in the user's time zone.
 * @param onSave Callback invoked when the user saves the date, with the date, or null if unknown.
 * @param onDismiss Callback invoked when the user cancels.
 * @param modifier Modifier to be applied to the dialog's content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccomplishmentDateDialog(
    kind: AccomplishmentKind,
    entry: CollectionEntry,
    today: LocalDate,
    onSave: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultDate = today.takeIf { entry.isValidAccomplishmentDate(it, today) }
    val editedPlatinum = entry.playStatus.platinum.takeIf { kind == AccomplishmentKind.PLATINUM }
    val initialDate = if (editedPlatinum != null) editedPlatinum.achievedOn else defaultDate
    // The date selected when the user stops telling it is unknown
    val knownDate = initialDate ?: defaultDate

    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate?.toUtcMillis(),
        initialDisplayedMonthMillis = (knownDate ?: today).toUtcMillis(),
        yearRange = accomplishmentYears(entry, today),
        selectableDates = remember(entry, today) { AccomplishmentDates(entry, today) }
    )
    val selected = state.selectedDateMillis?.toUtcDate()
    val isValid = selected == null || entry.isValidAccomplishmentDate(selected, today)
    val isChanged = editedPlatinum == null || selected != initialDate

    val isFinished = entry.playStatus.isFinished
    val title = when {
        kind == AccomplishmentKind.RUN ->
            R.string.game_details_accomplishment_dialog_run_title
        editedPlatinum != null ->
            R.string.game_details_accomplishment_dialog_edit_platinum_title
        else -> R.string.game_details_accomplishment_dialog_register_platinum_title
    }
    val hint = when {
        isFinished -> null
        kind == AccomplishmentKind.RUN -> R.string.game_details_accomplishment_dialog_first_run_hint
        else -> R.string.game_details_accomplishment_dialog_platinum_run_hint
    }

    // The date picker has a width of its own, so the platform's is not imposed
    ContentDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AccomplishmentDateDialogContent(
            title = stringResource(title),
            hint = hint?.let { stringResource(it) },
            state = state,
            isDateUnknownEnabled = knownDate != null,
            onDateUnknownChange = { unknown ->
                val date = if (unknown) null else knownDate?.toUtcMillis()
                state.selectedDateMillis = date
                if (date != null) state.displayedMonthMillis = date
            },
            isSaveEnabled = isValid && isChanged,
            onSave = { onSave(selected) },
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

/**
 * What [AccomplishmentDateDialog] displays, without its window, so that it can be previewed (see
 * [ContentDialog]): the [title], the date picker (a calendar), the option of telling that the date
 * is unknown, the [hint], if any, and the buttons.
 *
 * The date is unknown when none is selected: telling it is unknown clears the selection, and
 * picking a date tells it is known. The picker only shows the calendar (i.e. it has no text input
 * mode), as a date being typed is not selected yet, which would be taken for an unknown one.
 *
 * @param title The dialog's title.
 * @param hint What saving also changes, if anything.
 * @param state The picker's state, whose selected date is the one to save (none if unknown).
 * @param isDateUnknownEnabled Whether the user can change whether the date is unknown (i.e. there
 * is a date that can be picked).
 * @param onDateUnknownChange Callback invoked when the user tells whether the date is unknown.
 * @param isSaveEnabled Whether the date can be saved.
 * @param onSave Callback invoked when the user saves the date.
 * @param onDismiss Callback invoked when the user cancels.
 * @param modifier Modifier to be applied to the content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccomplishmentDateDialogContent(
    title: String,
    hint: String?,
    state: DatePickerState,
    isDateUnknownEnabled: Boolean,
    onDateUnknownChange: (Boolean) -> Unit,
    isSaveEnabled: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDateUnknown = state.selectedDateMillis == null
    val headlineModifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp)
    Surface(
        shape = DatePickerDefaults.shape,
        color = DatePickerDefaults.colors().containerColor,
        tonalElevation = DatePickerDefaults.TonalElevation,
        modifier = modifier
            .requiredWidth(PICKER_WIDTH)
            .testTag(AccomplishmentDateDialogTestTags.DIALOG)
    ) {
        Column {
            // The picker gives up room for the rest, if there is not enough for all
            Box(modifier = Modifier.weight(1f, fill = false)) {
                DatePicker(
                    state = state,
                    showModeToggle = false,
                    title = {
                        Text(
                            text = title,
                            modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                        )
                    },
                    headline = {
                        if (isDateUnknown) {
                            Text(
                                text = stringResource(
                                    R.string.game_details_accomplishment_dialog_date_unknown
                                ),
                                modifier = headlineModifier
                            )
                        } else {
                            DatePickerDefaults.DatePickerHeadline(
                                selectedDateMillis = state.selectedDateMillis,
                                displayMode = state.displayMode,
                                dateFormatter = remember { DatePickerDefaults.dateFormatter() },
                                modifier = headlineModifier
                            )
                        }
                    }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = isDateUnknown,
                        enabled = isDateUnknownEnabled,
                        role = Role.Checkbox,
                        onValueChange = onDateUnknownChange
                    )
                    .padding(horizontal = 12.dp)
                    .testTag(AccomplishmentDateDialogTestTags.DATE_UNKNOWN)
            ) {
                // The row is the toggleable element, so the checkbox does not handle clicks itself
                Checkbox(
                    checked = isDateUnknown,
                    onCheckedChange = null,
                    enabled = isDateUnknownEnabled
                )
                Text(
                    text = stringResource(R.string.game_details_accomplishment_dialog_date_unknown),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .testTag(AccomplishmentDateDialogTestTags.HINT)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp, bottom = 8.dp, end = 6.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag(AccomplishmentDateDialogTestTags.CANCEL_BUTTON)
                ) {
                    Text(text = stringResource(R.string.game_details_accomplishment_dialog_cancel))
                }
                TextButton(
                    onClick = onSave,
                    enabled = isSaveEnabled,
                    modifier = Modifier.testTag(AccomplishmentDateDialogTestTags.SAVE_BUTTON)
                ) {
                    Text(text = stringResource(R.string.game_details_accomplishment_dialog_save))
                }
            }
        }
    }
}

/**
 * The width of Material's date pickers, which their layout relies on (e.g. their calendar's 7
 * columns).
 */
private val PICKER_WIDTH = 360.dp

/**
 * The dates that can be picked for the accomplishments of the game of the given [entry] (see
 * [CollectionEntry.isValidAccomplishmentDate]).
 */
@OptIn(ExperimentalMaterial3Api::class)
private class AccomplishmentDates(
    private val entry: CollectionEntry,
    private val today: LocalDate
) : SelectableDates {

    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        entry.isValidAccomplishmentDate(utcTimeMillis.toUtcDate(), today)

    override fun isSelectableYear(year: Int): Boolean =
        year in accomplishmentYears(entry, today)
}

/**
 * The years displayed by the picker: from the game's release year, if known, up to the current
 * one. If the game was not released yet, only the current one, none of whose dates is valid.
 */
private fun accomplishmentYears(entry: CollectionEntry, today: LocalDate): IntRange {
    val first = entry.game.releaseDate?.year ?: DatePickerDefaults.YearRange.first
    return minOf(first, today.year)..today.year
}

// The picker expresses dates as the milliseconds of their start, in UTC

private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toUtcDate(): LocalDate =
    Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

// Testing & preview utilities

object AccomplishmentDateDialogTestTags {
    const val DIALOG = "AccomplishmentDateDialog"
    const val DATE_UNKNOWN = "AccomplishmentDateDialogDateUnknown"
    const val HINT = "AccomplishmentDateDialogHint"
    const val CANCEL_BUTTON = "AccomplishmentDateDialogCancelButton"
    const val SAVE_BUTTON = "AccomplishmentDateDialogSaveButton"
}

@Suppress("Unused")
class AccomplishmentDateDialogPreviews {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun PreviewOf(title: Int, hint: Int?, date: LocalDate?) {
        DemoGameVaultTheme {
            AccomplishmentDateDialogContent(
                title = stringResource(title),
                hint = hint?.let { stringResource(it) },
                state = rememberDatePickerState(
                    initialSelectedDateMillis = date?.toUtcMillis(),
                    initialDisplayedMonthMillis = LocalDate(2026, 11, 1).toUtcMillis()
                ),
                isDateUnknownEnabled = true,
                onDateUnknownChange = { },
                isSaveEnabled = true,
                onSave = { },
                onDismiss = { }
            )
        }
    }

    @Preview(name = "First run")
    @Composable
    fun FirstRunPreview() = PreviewOf(
        title = R.string.game_details_accomplishment_dialog_run_title,
        hint = R.string.game_details_accomplishment_dialog_first_run_hint,
        date = LocalDate(2026, 11, 28)
    )

    @Preview(name = "Platinum, date unknown")
    @Composable
    fun UnknownPlatinumPreview() = PreviewOf(
        title = R.string.game_details_accomplishment_dialog_edit_platinum_title,
        hint = null,
        date = null
    )
}
