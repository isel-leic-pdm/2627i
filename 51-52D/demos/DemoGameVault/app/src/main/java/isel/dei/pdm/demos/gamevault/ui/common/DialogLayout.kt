package isel.dei.pdm.demos.gamevault.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme

// The app's dialogs are split in two, so that what they display can be previewed: Material's
// dialogs (e.g. AlertDialog) are displayed in a window of their own, which previews do not render.
// - The content: what the dialog displays, laid out by DialogLayout, which does not depend on the
//   window, and is therefore previewable.
// - The dialog: the content displayed in the window (see ContentDialog), which handles its
//   dismissal (e.g. clicking outside, or the system's back).

/**
 * Displays the given [content] in a dialog window, as a Material alert dialog does, without
 * imposing its layout (see [DialogLayout]). Its content is to be previewed apart, as previews do
 * not render dialog windows.
 *
 * @param onDismissRequest Callback invoked when the user dismisses the dialog by clicking outside
 * it, or through the system's back.
 * @param properties The window's properties (e.g. not to impose the platform's width, for content
 * with a width of its own, such as a date picker).
 * @param content The dialog's content, typically laid out by [DialogLayout].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest, properties = properties) {
        content()
    }
}

/**
 * Displays the given [content] in a full-screen dialog window, meant for focused tasks that need
 * room (e.g. typing long text, on a phone, along with the keyboard). The window is laid out edge
 * to edge, so the content is to handle the window insets (e.g. those of the system bars and of the
 * keyboard). Like [ContentDialog], its content is to be previewed apart.
 *
 * @param onDismissRequest Callback invoked when the user dismisses the dialog through the
 * system's back.
 * @param content The dialog's content, which fills the screen.
 */
@Composable
fun FullScreenContentDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        content = content
    )
}

/**
 * The layout of a Material alert dialog, without its window (see [ContentDialog]): its
 * [title], above its [text], above its buttons, at the end, the [dismissButton] (if any) before
 * the [confirmButton]. It uses the alert dialogs' defaults (e.g. shape, colors and typography).
 *
 * @param title The dialog's title.
 * @param text The dialog's text, which may include input fields.
 * @param confirmButton The button that confirms the dialog. It may be a row of buttons, if the
 * dialog has several confirming options.
 * @param modifier Modifier to be applied to the layout.
 * @param dismissButton The button that dismisses the dialog, if any.
 */
@Composable
fun DialogLayout(
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
        modifier = modifier.widthIn(min = MIN_WIDTH, max = MAX_WIDTH)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.titleContentColor) {
                ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                    Box(modifier = Modifier.padding(bottom = 16.dp)) { title() }
                }
            }
            CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.textContentColor) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                    Box(modifier = Modifier.padding(bottom = 24.dp)) { text() }
                }
            }
            Box(modifier = Modifier.align(Alignment.End)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/**
 * The width bounds of Material's dialogs.
 */
private val MIN_WIDTH = 280.dp
private val MAX_WIDTH = 560.dp

// Testing & preview utilities

@Suppress("Unused")
class DialogLayoutPreviews {

    @Preview(name = "Dialog layout")
    @Composable
    fun DialogLayoutPreview() {
        DemoGameVaultTheme {
            DialogLayout(
                title = { Text("Title") },
                text = { Text("The dialog's text, which explains what is being asked.") },
                confirmButton = { TextButton(onClick = { }) { Text("Confirm") } },
                dismissButton = { TextButton(onClick = { }) { Text("Dismiss") } }
            )
        }
    }
}
