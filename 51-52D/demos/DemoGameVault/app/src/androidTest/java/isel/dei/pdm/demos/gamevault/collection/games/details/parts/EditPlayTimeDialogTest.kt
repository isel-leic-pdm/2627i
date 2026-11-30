package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditPlayTimeDialogTestTags.CANCEL_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditPlayTimeDialogTestTags.HOURS_FIELD
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditPlayTimeDialogTestTags.MINUTES_FIELD
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.EditPlayTimeDialogTestTags.SAVE_BUTTON
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayTime
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EditPlayTimeDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * The outcomes of the dialog: the saved play time, or null if cancelled.
     */
    private val outcomes = mutableListOf<PlayTime?>()

    private fun setDialogContent(playTime: PlayTime = PlayTime(132, 45)) {
        composeTestRule.setContent {
            DemoGameVaultTheme {
                EditPlayTimeDialog(
                    playTime = playTime,
                    onSave = { outcomes += it },
                    onDismiss = { outcomes += null }
                )
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    @Test
    fun starts_from_the_current_play_time() {
        setDialogContent()

        composeTestRule
            .onNodeWithText(context.getString(R.string.game_details_play_time_dialog_title))
            .assertIsDisplayed()
        node(HOURS_FIELD).assertTextContains("132")
        node(MINUTES_FIELD).assertTextContains("45")
    }

    @Test
    fun saving_unchanged_saves_the_current_play_time() {
        setDialogContent()

        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<PlayTime?>(PlayTime(132, 45)), outcomes)
    }

    @Test
    fun saving_saves_the_typed_play_time() {
        setDialogContent()

        node(HOURS_FIELD).performTextReplacement("4")
        node(MINUTES_FIELD).performTextReplacement("5")
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<PlayTime?>(PlayTime(4, 5)), outcomes)
    }

    @Test
    fun empty_fields_count_as_zero() {
        setDialogContent()

        node(HOURS_FIELD).performTextReplacement("")
        node(MINUTES_FIELD).performTextReplacement("")
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<PlayTime?>(PlayTime()), outcomes)
    }

    @Test
    fun only_digits_are_accepted() {
        setDialogContent()

        node(HOURS_FIELD).performTextReplacement("1a")
        node(MINUTES_FIELD).performTextReplacement("-3")

        node(HOURS_FIELD).assertTextContains("132")
        node(MINUTES_FIELD).assertTextContains("45")
    }

    @Test
    fun minutes_from_60_are_reported_and_cannot_be_saved() {
        setDialogContent()

        node(MINUTES_FIELD).performTextReplacement("60")

        composeTestRule
            .onNodeWithText(context.getString(R.string.game_details_play_time_dialog_minutes_error))
            .assertIsDisplayed()
        node(SAVE_BUTTON).assertIsNotEnabled().performClick()
        assertEquals(emptyList<PlayTime?>(), outcomes)

        node(MINUTES_FIELD).performTextReplacement("59")
        node(SAVE_BUTTON).assertIsEnabled()
    }

    @Test
    fun cancelling_saves_nothing() {
        setDialogContent()

        node(HOURS_FIELD).performTextReplacement("4")
        node(CANCEL_BUTTON).performClick()

        assertEquals(listOf<PlayTime?>(null), outcomes)
    }
}
