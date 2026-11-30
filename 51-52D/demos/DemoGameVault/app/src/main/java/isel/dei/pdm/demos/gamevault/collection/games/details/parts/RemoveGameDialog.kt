package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.ui.common.ContentDialog
import isel.dei.pdm.demos.gamevault.ui.common.DialogLayout
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme

/**
 * The dialog through which the user confirms removing a game from the collection. Removing it
 * deletes everything the user registered about it (i.e. its play status, history and notes), and
 * cannot be undone, which the user is told, the removal being displayed as destructive.
 *
 * The dialog only emits the user's intents. What it displays is [RemoveGameDialogContent],
 * displayed in a dialog window (see [ContentDialog]).
 *
 * @param gameName The name of the game to be removed.
 * @param onRemove Callback invoked when the user confirms the removal.
 * @param onDismiss Callback invoked when the user keeps the game.
 * @param modifier Modifier to be applied to the dialog's content.
 */
@Composable
fun RemoveGameDialog(
    gameName: String,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ContentDialog(onDismissRequest = onDismiss) {
        RemoveGameDialogContent(
            gameName = gameName,
            onRemove = onRemove,
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

/**
 * What [RemoveGameDialog] displays, without its window, so that it can be previewed (see
 * [ContentDialog]). The parameters are those of [RemoveGameDialog].
 */
@Composable
fun RemoveGameDialogContent(
    gameName: String,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    DialogLayout(
        title = { Text(text = stringResource(R.string.game_details_remove_dialog_title)) },
        text = {
            Text(
                text = stringResource(R.string.game_details_remove_dialog_message, gameName),
                modifier = Modifier.testTag(RemoveGameDialogTestTags.MESSAGE)
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(RemoveGameDialogTestTags.CANCEL_BUTTON)
            ) {
                Text(text = stringResource(R.string.game_details_remove_dialog_cancel))
            }
        },
        confirmButton = {
            // Destructive, so displayed in the error color
            TextButton(
                onClick = onRemove,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.testTag(RemoveGameDialogTestTags.REMOVE_BUTTON)
            ) {
                Text(text = stringResource(R.string.game_details_remove_dialog_remove))
            }
        },
        modifier = modifier.testTag(RemoveGameDialogTestTags.DIALOG)
    )
}

// Testing & preview utilities

object RemoveGameDialogTestTags {
    const val DIALOG = "RemoveGameDialog"
    const val MESSAGE = "RemoveGameDialogMessage"
    const val CANCEL_BUTTON = "RemoveGameDialogCancelButton"
    const val REMOVE_BUTTON = "RemoveGameDialogRemoveButton"
}

@Suppress("Unused")
class RemoveGameDialogPreviews {

    @Preview(name = "Removing a game")
    @Composable
    fun RemovingPreview() {
        DemoGameVaultTheme {
            RemoveGameDialogContent(
                gameName = "Elden Ring",
                onRemove = { },
                onDismiss = { }
            )
        }
    }
}
