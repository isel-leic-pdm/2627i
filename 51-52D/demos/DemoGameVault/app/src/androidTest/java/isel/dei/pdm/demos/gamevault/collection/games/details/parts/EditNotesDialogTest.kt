package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditNotesDialogTestTags.CLOSE_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditNotesDialogTestTags.DISCARD_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditNotesDialogTestTags.FIELD
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditNotesDialogTestTags.LENGTH
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditNotesDialogTestTags.SAVE_BUTTON
import isel.dei.pdm.demos.gamevault.domain.NonBlankString
import isel.dei.pdm.demos.gamevault.domain.collection.games.CollectionEntry.Companion.MAX_NOTES_LENGTH
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EditNotesDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * The outcomes of the dialog: the saved text, or null if closed without saving.
     */
    private val outcomes = mutableListOf<String?>()

    private fun setDialogContent(notes: NonBlankString? = NonBlankString("Stopped at Malenia.")) {
        composeTestRule.setContent {
            DemoGameVaultTheme {
                EditNotesDialog(
                    notes = notes,
                    onSave = { outcomes += it },
                    onDismiss = { outcomes += null }
                )
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    /**
     * The length counter, which is merged into the field, as its supporting text.
     */
    private fun length() = composeTestRule.onNodeWithTag(LENGTH, useUnmergedTree = true)

    @Test
    fun starts_from_the_current_notes_with_the_field_focused() {
        setDialogContent()

        node(FIELD).assertTextContains("Stopped at Malenia.").assertIsFocused()
        length().assertTextEquals("19 / $MAX_NOTES_LENGTH")
    }

    @Test
    fun without_changes_neither_saving_nor_discarding_is_enabled() {
        setDialogContent()

        node(SAVE_BUTTON).assertIsNotEnabled()
        node(DISCARD_BUTTON).assertIsNotEnabled()
        node(CLOSE_BUTTON).assertIsEnabled()
    }

    @Test
    fun changes_enable_saving_and_discarding() {
        setDialogContent()

        node(FIELD).performTextReplacement("Next run: faith build.")

        node(SAVE_BUTTON).assertIsEnabled()
        node(DISCARD_BUTTON).assertIsEnabled()
    }

    @Test
    fun reverting_the_changes_disables_saving_and_discarding() {
        setDialogContent()

        node(FIELD).performTextReplacement("Next run: faith build.")
        node(FIELD).performTextReplacement("Stopped at Malenia.")

        node(SAVE_BUTTON).assertIsNotEnabled()
        node(DISCARD_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun saving_saves_the_typed_text() {
        setDialogContent()

        node(FIELD).performTextReplacement("Next run: faith build.")
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<String?>("Next run: faith build."), outcomes)
    }

    @Test
    fun clearing_the_notes_saves_empty_text() {
        setDialogContent()

        node(FIELD).performTextReplacement("")
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<String?>(""), outcomes)
    }

    @Test
    fun discarding_saves_nothing() {
        setDialogContent()

        node(FIELD).performTextReplacement("Next run: faith build.")
        node(DISCARD_BUTTON).performClick()

        assertEquals(listOf<String?>(null), outcomes)
    }

    @Test
    fun closing_with_changes_saves_nothing() {
        setDialogContent()

        node(FIELD).performTextReplacement("Next run: faith build.")
        node(CLOSE_BUTTON).performClick()

        assertEquals(listOf<String?>(null), outcomes)
    }

    @Test
    fun text_longer_than_the_maximum_is_cut() {
        setDialogContent(notes = null)

        node(FIELD).performTextReplacement("a".repeat(MAX_NOTES_LENGTH + 10))
        node(SAVE_BUTTON).performClick()

        length().assertTextEquals("$MAX_NOTES_LENGTH / $MAX_NOTES_LENGTH")
        assertEquals(listOf<String?>("a".repeat(MAX_NOTES_LENGTH)), outcomes)
    }
}
