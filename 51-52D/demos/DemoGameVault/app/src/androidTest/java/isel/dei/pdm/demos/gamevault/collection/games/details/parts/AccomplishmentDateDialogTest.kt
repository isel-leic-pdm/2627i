package isel.dei.pdm.demos.gamevault.collection.games.details.parts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.AccomplishmentDateDialogTestTags.CANCEL_BUTTON
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.AccomplishmentDateDialogTestTags.DATE_UNKNOWN
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.AccomplishmentDateDialogTestTags.HINT
import isel.dei.pdm.demos.gamevault.collection.games.details.parts.AccomplishmentDateDialogTestTags.SAVE_BUTTON
import isel.dei.pdm.demos.gamevault.domain.collection.games.Accomplishment
import isel.dei.pdm.demos.gamevault.domain.collection.games.CollectionEntry
import isel.dei.pdm.demos.gamevault.domain.collection.games.Game
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus.State
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayTime
import isel.dei.pdm.demos.gamevault.domain.collection.platforms.Platform
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Tests for [AccomplishmentDateDialog]. The days of the calendar are found by their dates, as
 * described by the picker in English, the language of the test devices.
 */
class AccomplishmentDateDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val today = LocalDate(2026, 11, 18)
    private val ps5 = Platform(1L, "PS5", "PlayStation 5")

    private fun entry(
        releaseDate: LocalDate? = null,
        playStatus: PlayStatus = PlayStatus(PlayTime(10, 0), State.PLAYING)
    ) = CollectionEntry(
        game = Game(1L, "Elden Ring", releaseDate = releaseDate),
        platforms = setOf(ps5),
        playStatus = playStatus
    )

    private val finishedWithPlatinum = PlayStatus(
        timeSpent = PlayTime(80, 0),
        state = State.FINISHED,
        completedRuns = listOf(Accomplishment(LocalDate(2026, 11, 1))),
        platinum = Accomplishment(LocalDate(2026, 11, 10))
    )

    /**
     * The saved dates (null if unknown).
     */
    private val saved = mutableListOf<LocalDate?>()
    private var dismissals = 0

    private fun setDialogContent(
        kind: AccomplishmentKind = AccomplishmentKind.RUN,
        entry: CollectionEntry = entry()
    ) {
        composeTestRule.setContent {
            DemoGameVaultTheme {
                AccomplishmentDateDialog(
                    kind = kind,
                    entry = entry,
                    today = today,
                    onSave = { saved += it },
                    onDismiss = { dismissals++ }
                )
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    /**
     * The calendar's day of November 2026 with the given number.
     */
    private fun day(dayOfMonth: Int) = composeTestRule.onNode(
        hasText("November $dayOfMonth, 2026", substring = true) and hasClickAction()
    )

    /**
     * The hint, which is not merged into any other node.
     */
    private fun hint() = composeTestRule.onNodeWithTag(HINT)

    @Test
    fun a_new_run_starts_on_today_and_is_saved() {
        setDialogContent()

        node(DATE_UNKNOWN).assertIsOff()
        node(SAVE_BUTTON).assertIsEnabled().performClick()

        assertEquals(listOf<LocalDate?>(today), saved)
    }

    @Test
    fun picking_another_date_saves_it() {
        setDialogContent()

        day(10).performClick()
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<LocalDate?>(LocalDate(2026, 11, 10)), saved)
    }

    @Test
    fun telling_the_date_is_unknown_saves_no_date() {
        setDialogContent()

        node(DATE_UNKNOWN).performClick().assertIsOn()
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<LocalDate?>(null), saved)
    }

    @Test
    fun picking_a_date_tells_it_is_known() {
        setDialogContent()

        node(DATE_UNKNOWN).performClick()
        day(12).performClick()

        node(DATE_UNKNOWN).assertIsOff()
    }

    @Test
    fun dates_after_today_or_before_the_release_cannot_be_picked() {
        setDialogContent(entry = entry(releaseDate = LocalDate(2026, 11, 5)))

        day(19).assertIsNotEnabled()
        day(4).assertIsNotEnabled()
        day(5).assertIsEnabled()
        day(18).assertIsEnabled()
    }

    @Test
    fun the_date_of_an_unreleased_game_can_only_be_unknown() {
        setDialogContent(entry = entry(releaseDate = LocalDate(2027, 1, 1)))

        node(DATE_UNKNOWN).assertIsOn().assertIsNotEnabled()
        day(18).assertIsNotEnabled()
        node(SAVE_BUTTON).performClick()

        assertEquals(listOf<LocalDate?>(null), saved)
    }

    @Test
    fun editing_the_platinum_starts_on_its_date_and_requires_a_change() {
        setDialogContent(
            kind = AccomplishmentKind.PLATINUM,
            entry = entry(playStatus = finishedWithPlatinum)
        )

        node(SAVE_BUTTON).assertIsNotEnabled()
        day(12).performClick()
        node(SAVE_BUTTON).assertIsEnabled().performClick()

        assertEquals(listOf<LocalDate?>(LocalDate(2026, 11, 12)), saved)
    }

    @Test
    fun cancelling_saves_nothing() {
        setDialogContent()

        day(10).performClick()
        node(CANCEL_BUTTON).performClick()

        assertEquals(emptyList<LocalDate?>(), saved)
        assertEquals(1, dismissals)
    }

    @Test
    fun accomplishments_that_finish_the_game_are_told_so() {
        setDialogContent(kind = AccomplishmentKind.PLATINUM)

        hint().assertIsDisplayed()
    }

    @Test
    fun accomplishments_of_finished_games_have_no_hint() {
        setDialogContent(entry = entry(playStatus = finishedWithPlatinum))

        hint().assertDoesNotExist()
    }
}
