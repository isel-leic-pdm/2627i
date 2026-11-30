package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.RemoveGameDialogTestTags.CANCEL_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.RemoveGameDialogTestTags.DIALOG
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.RemoveGameDialogTestTags.MESSAGE
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.RemoveGameDialogTestTags.REMOVE_BUTTON
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RemoveGameDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var removals = 0
    private var dismissals = 0

    private fun setDialogContent() {
        composeTestRule.setContent {
            DemoGameVaultTheme {
                RemoveGameDialog(
                    gameName = "Elden Ring",
                    onRemove = { removals++ },
                    onDismiss = { dismissals++ }
                )
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    @Test
    fun the_game_to_be_removed_is_named() {
        setDialogContent()

        node(DIALOG).assertIsDisplayed()
        node(MESSAGE).assertTextContains("Elden Ring", substring = true)
    }

    @Test
    fun confirming_removes_the_game() {
        setDialogContent()

        node(REMOVE_BUTTON).performClick()

        assertEquals(1, removals)
        assertEquals(0, dismissals)
    }

    @Test
    fun cancelling_keeps_the_game() {
        setDialogContent()

        node(CANCEL_BUTTON).performClick()

        assertEquals(0, removals)
        assertEquals(1, dismissals)
    }
}
