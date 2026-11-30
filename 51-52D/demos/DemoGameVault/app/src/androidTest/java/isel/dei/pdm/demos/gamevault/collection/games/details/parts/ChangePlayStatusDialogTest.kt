package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.ChangePlayStatusDialogTestTags.CANCEL_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.ChangePlayStatusDialogTestTags.FINISHED_HINT
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.ChangePlayStatusDialogTestTags.SAVE_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.ChangePlayStatusDialogTestTags.option
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus.State
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChangePlayStatusDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * The outcomes of the dialog: the saved state, or null if cancelled.
     */
    private val outcomes = mutableListOf<State?>()

    private fun setDialogContent(currentState: State = State.PLAYING, isFinished: Boolean = false) {
        composeTestRule.setContent {
            DemoGameVaultTheme {
                ChangePlayStatusDialog(
                    currentState = currentState,
                    isFinished = isFinished,
                    onSave = { outcomes += it },
                    onDismiss = { outcomes += null }
                )
            }
        }
    }

    private fun optionOf(state: State) =
        composeTestRule.onNodeWithTag(option(state)).performScrollTo()

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    /**
     * The hint of the FINISHED option, which is merged into the option, as it is selectable.
     */
    private fun finishedHint() = composeTestRule.onNodeWithTag(FINISHED_HINT, useUnmergedTree = true)

    @Test
    fun all_states_but_none_are_offered_with_the_current_one_selected() {
        setDialogContent(currentState = State.PAUSED)

        optionOf(State.PAUSED).assertIsSelected()
        listOf(State.BACKLOG, State.PLAYING, State.FINISHED, State.DROPPED).forEach {
            optionOf(it).assertIsNotSelected()
        }
        node(option(State.NONE)).assertDoesNotExist()
    }

    @Test
    fun the_current_state_cannot_be_saved() {
        setDialogContent()

        node(SAVE_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun selecting_another_state_saves_it() {
        setDialogContent()

        optionOf(State.DROPPED).performClick().assertIsSelected()
        node(SAVE_BUTTON).assertIsEnabled().performClick()

        assertEquals(listOf<State?>(State.DROPPED), outcomes)
    }

    @Test
    fun selecting_the_current_state_again_cannot_be_saved() {
        setDialogContent()

        optionOf(State.DROPPED).performClick()
        optionOf(State.PLAYING).performClick()

        node(SAVE_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun cancelling_saves_nothing() {
        setDialogContent()

        optionOf(State.DROPPED).performClick()
        node(CANCEL_BUTTON).performClick()

        assertEquals(listOf<State?>(null), outcomes)
    }

    @Test
    fun finishing_a_game_never_finished_tells_that_an_undated_run_is_added() {
        setDialogContent(isFinished = false)

        optionOf(State.FINISHED)
        finishedHint().assertIsDisplayed()
    }

    @Test
    fun finishing_a_game_already_finished_adds_no_run() {
        setDialogContent(isFinished = true)

        finishedHint().assertDoesNotExist()
    }
}
