package isel.dei.pdm.demos.gamevault.domain.collection.games

import isel.dei.pdm.demos.gamevault.domain.NonBlankString
import isel.dei.pdm.demos.gamevault.domain.collection.games.PlayStatus.State
import isel.dei.pdm.demos.gamevault.domain.collection.platforms.Platform
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CollectionEntryTests {

    private val game = Game(1L, "Elden Ring")
    private val platform = Platform(1L, "PS5", "PlayStation 5")
    private val switch = Platform(2L, "Switch", "Nintendo Switch")
    private val addedAt = Instant.parse("2026-01-15T10:00:00Z")
    private val sessionStart = Instant.parse("2026-11-08T20:00:00Z")
    private val completedOn = LocalDate(2026, 11, 8)
    private val today = LocalDate(2026, 11, 28)
    private val releaseDate = LocalDate(2022, 2, 25)
    private val firstRun = Accomplishment(LocalDate(2025, 1, 1))

    private fun entry(
        state: State = State.PLAYING,
        timeSpent: PlayTime = PlayTime(10, 0),
        completedRuns: List<Accomplishment> = emptyList(),
        sessionStartTime: Instant? = null,
        game: Game = this.game
    ) = CollectionEntry(
        game = game,
        platforms = setOf(platform),
        playStatus = PlayStatus(timeSpent, state, completedRuns),
        addedAt = addedAt,
        sessionStartTime = sessionStartTime
    )

    private fun entryInSession() = entry(sessionStartTime = sessionStart)

    // Construction

    @Test
    fun `CollectionEntry has default play status, no active session and no notes by default`() {
        // Act
        val entry = CollectionEntry(game, setOf(platform))

        // Assert
        assertEquals(PlayStatus(), entry.playStatus)
        assertNull(entry.sessionStartTime)
        assertFalse(entry.isSessionActive)
        assertNull(entry.notes)
    }

    @Test
    fun `CollectionEntry is added now by default`() {
        // Arrange
        val before = Clock.System.now()

        // Act
        val entry = CollectionEntry(game, setOf(platform))

        // Assert
        val after = Clock.System.now()
        assertTrue(entry.addedAt in before..after)
    }

    @Test
    fun `CollectionEntry must be owned on at least one platform`() {
        assertFailsWith<IllegalArgumentException> {
            CollectionEntry(game, emptySet())
        }
    }

    @Test
    fun `CollectionEntry platforms cannot include versions of the same platform`() {
        // Games are oblivious of versions: owned on the PS5 Slim is owned on the PS5
        val slim = Platform(3L, "PS5", "PlayStation 5", version = "Slim")

        assertFailsWith<IllegalArgumentException> {
            CollectionEntry(game, setOf(platform, slim))
        }
    }

    @Test
    fun `CollectionEntry with an active session must be PLAYING`() {
        assertTrue(entry(state = State.PLAYING, sessionStartTime = sessionStart).isSessionActive)
        assertFailsWith<IllegalArgumentException> {
            entry(state = State.PAUSED, sessionStartTime = sessionStart)
        }
    }

    // Platforms

    @Test
    fun `isOwnedOn recognizes the platforms regardless of their versions`() {
        val entry = entry()

        assertTrue(entry.isOwnedOn(platform))
        assertTrue(entry.isOwnedOn(Platform(3L, "PS5", "PlayStation 5", version = "Slim")))
        assertFalse(entry.isOwnedOn(switch))
    }

    @Test
    fun `addPlatform adds the platform after the existing ones and keeps the rest of the entry`() {
        // Arrange
        val entry = entry(state = State.FINISHED, completedRuns = listOf(Accomplishment(completedOn)))

        // Act
        val updated = entry.addPlatform(switch)

        // Assert
        assertEquals(listOf(platform, switch), updated.platforms.toList())
        assertEquals(entry.playStatus, updated.playStatus)
        assertEquals(entry.game, updated.game)
        assertEquals(entry.addedAt, updated.addedAt)
    }

    @Test
    fun `addPlatform has no effect if the game is already owned on the platform`() {
        // Arrange
        val entry = entry()

        // Act - Even if given another version of the platform
        val updated = entry.addPlatform(Platform(3L, "PS5", "PlayStation 5", version = "Pro"))

        // Assert
        assertEquals(entry, updated)
    }

    // What the play status allows, depending on the session

    @Test
    fun `canBeChanged holds only without an active session`() {
        assertTrue(entry().canBeChanged)
        assertTrue(entry(state = State.FINISHED, completedRuns = listOf(firstRun)).canBeChanged)
        assertFalse(entryInSession().canBeChanged)
        assertFalse(
            entry(completedRuns = listOf(firstRun), sessionStartTime = sessionStart).canBeChanged
        )
    }

    @Test
    fun `canCorrectPlayTime holds without an active session once the game is categorized`() {
        assertTrue(entry().canCorrectPlayTime)
        assertTrue(entry(state = State.BACKLOG, timeSpent = PlayTime()).canCorrectPlayTime)
        assertFalse(entry(state = State.NONE, timeSpent = PlayTime()).canCorrectPlayTime)
        assertFalse(entryInSession().canCorrectPlayTime)
    }

    // Play status operations: each one updates the play status only

    @Test
    fun `updateStatus updates the play status state`() {
        // Act
        val updated = entry().updateStatus(State.PAUSED)

        // Assert
        assertEquals(State.PAUSED, updated.playStatus.state)
        assertEquals(PlayTime(10, 0), updated.playStatus.timeSpent)
    }

    @Test
    fun `addRun adds a run completed on the given date to the play status`() {
        val updated = entry().addRun(completedOn, today)

        assertEquals(listOf(Accomplishment(completedOn)), updated.playStatus.completedRuns)
        assertEquals(State.FINISHED, updated.playStatus.state)
    }

    @Test
    fun `addPlatinum registers the platinum with the given date in the play status`() {
        val updated = entry(completedRuns = listOf(firstRun)).addPlatinum(completedOn, today)

        assertEquals(Accomplishment(completedOn), updated.playStatus.platinum)
    }

    @Test
    fun `addPlayTime adds the duration to the play status time spent`() {
        val updated = entry().addPlayTime(90.minutes)

        assertEquals(PlayTime(11, 30), updated.playStatus.timeSpent)
    }

    @Test
    fun `correctPlayTime replaces the play status time spent`() {
        val updated = entry().correctPlayTime(PlayTime(4, 15))

        assertEquals(PlayTime(4, 15), updated.playStatus.timeSpent)
        assertEquals(State.PLAYING, updated.playStatus.state)
    }

    @Test
    fun `correctPlayTime may clear the play time`() {
        val updated = entry().correctPlayTime(PlayTime())

        assertTrue(updated.playStatus.timeSpent.isNotRecorded)
    }

    @Test
    fun `correctPlayTime before the game is categorized is rejected`() {
        assertFailsWith<IllegalStateException> {
            entry(state = State.NONE, timeSpent = PlayTime()).correctPlayTime(PlayTime(1, 0))
        }
    }

    @Test
    fun `play status operations keep the remaining properties of the entry`() {
        val entry = entry(completedRuns = listOf(firstRun))

        listOf(
            entry.updateStatus(State.PAUSED),
            entry.addRun(completedOn, today),
            entry.addPlatinum(completedOn, today),
            entry.addPlayTime(30.minutes),
            entry.correctPlayTime(PlayTime(4, 15))
        ).forEach { updated ->
            assertEquals(game, updated.game)
            assertEquals(setOf(platform), updated.platforms)
            assertEquals(addedAt, updated.addedAt)
            assertNull(updated.sessionStartTime)
        }
    }

    // Play status operations during a session: all are rejected, as the play status can only be
    // changed by ending the session

    @Test
    fun `changing the state during a session is rejected`() {
        State.entries.forEach { state ->
            assertFailsWith<IllegalStateException> {
                entryInSession().updateStatus(state)
            }
        }
    }

    @Test
    fun `adding a run during a session is rejected`() {
        // Whether it would finish the game for the first time, or it is a replay
        val replaying = entry(completedRuns = listOf(firstRun), sessionStartTime = sessionStart)
        listOf(entryInSession(), replaying).forEach { entry ->
            assertFailsWith<IllegalStateException> {
                entry.addRun(completedOn, today)
            }
        }
    }

    @Test
    fun `adding the platinum during a session is rejected`() {
        val replaying = entry(completedRuns = listOf(firstRun), sessionStartTime = sessionStart)
        listOf(entryInSession(), replaying).forEach { entry ->
            assertFailsWith<IllegalStateException> {
                entry.addPlatinum(completedOn, today)
            }
        }
    }

    @Test
    fun `adding and correcting play time during a session are rejected`() {
        assertFailsWith<IllegalStateException> {
            entryInSession().addPlayTime(10.minutes)
        }
        assertFailsWith<IllegalStateException> {
            entryInSession().correctPlayTime(PlayTime(4, 15))
        }
    }

    // Accomplishment dates

    private fun released() = entry(game = Game(1L, "Elden Ring", releaseDate = releaseDate))

    @Test
    fun `isValidAccomplishmentDate holds from the release date up to today`() {
        val entry = released()

        assertTrue(entry.isValidAccomplishmentDate(releaseDate, today))
        assertTrue(entry.isValidAccomplishmentDate(completedOn, today))
        assertTrue(entry.isValidAccomplishmentDate(today, today))
        assertFalse(entry.isValidAccomplishmentDate(LocalDate(2022, 2, 24), today))
        assertFalse(entry.isValidAccomplishmentDate(LocalDate(2026, 11, 29), today))
    }

    @Test
    fun `isValidAccomplishmentDate is only bounded by today if the release date is unknown`() {
        val entry = entry()

        assertTrue(entry.isValidAccomplishmentDate(LocalDate(1990, 1, 1), today))
        assertFalse(entry.isValidAccomplishmentDate(LocalDate(2026, 11, 29), today))
    }

    @Test
    fun `isValidAccomplishmentDate never holds for games not released yet`() {
        val unreleased = entry(game = Game(1L, "Elden Ring", releaseDate = LocalDate(2027, 1, 1)))

        assertFalse(unreleased.isValidAccomplishmentDate(today, today))
        assertFalse(unreleased.isValidAccomplishmentDate(LocalDate(2027, 1, 1), today))
    }

    @Test
    fun `adding a run or the platinum with an invalid date is rejected`() {
        val entry = released()
        val invalid = listOf(LocalDate(2022, 2, 24), LocalDate(2026, 11, 29))

        invalid.forEach { date ->
            assertFailsWith<IllegalArgumentException> { entry.addRun(date, today) }
            assertFailsWith<IllegalArgumentException> { entry.addPlatinum(date, today) }
        }
    }

    @Test
    fun `adding a run or the platinum without a date is valid even for unreleased games`() {
        val unreleased = entry(game = Game(1L, "Elden Ring", releaseDate = LocalDate(2027, 1, 1)))

        assertEquals(
            listOf(Accomplishment(null)),
            unreleased.addRun(null, today).playStatus.completedRuns
        )
        assertEquals(Accomplishment(null), unreleased.addPlatinum(null, today).playStatus.platinum)
    }

    @Test
    fun `adding a run or the platinum on the release date or today is valid`() {
        val entry = released()

        listOf(releaseDate, today).forEach { date ->
            assertEquals(
                listOf(Accomplishment(date)),
                entry.addRun(date, today).playStatus.completedRuns
            )
            assertEquals(Accomplishment(date), entry.addPlatinum(date, today).playStatus.platinum)
        }
    }

    @Test
    fun `addPlatinum without completed runs finishes the entry`() {
        val updated = entry().addPlatinum(completedOn, today)

        assertEquals(listOf(Accomplishment(completedOn)), updated.playStatus.completedRuns)
        assertEquals(State.FINISHED, updated.playStatus.state)
    }

    // Notes

    @Test
    fun `CollectionEntry notes cannot exceed MAX_NOTES_LENGTH characters`() {
        val longest = NonBlankString("a".repeat(CollectionEntry.MAX_NOTES_LENGTH))

        assertEquals(longest, entry().updateNotes(longest).notes)
        assertFailsWith<IllegalArgumentException> {
            entry().updateNotes(NonBlankString("a".repeat(CollectionEntry.MAX_NOTES_LENGTH + 1)))
        }
    }

    @Test
    fun `updateNotes replaces the notes and keeps the rest of the entry`() {
        val entry = entry().updateNotes(NonBlankString("Stopped at Malenia."))

        val updated = entry.updateNotes(NonBlankString("Next run: faith build."))

        assertEquals(NonBlankString("Next run: faith build."), updated.notes)
        assertEquals(entry.copy(notes = updated.notes), updated)
    }

    @Test
    fun `updateNotes with null clears the notes`() {
        val entry = entry().updateNotes(NonBlankString("Stopped at Malenia."))

        assertNull(entry.updateNotes(null).notes)
    }

    @Test
    fun `updateNotes during a session keeps it active`() {
        val updated = entryInSession().updateNotes(NonBlankString("Stopped at Malenia."))

        assertEquals(NonBlankString("Stopped at Malenia."), updated.notes)
        assertEquals(sessionStart, updated.sessionStartTime)
    }

    // Starting sessions

    @Test
    fun `startSession registers its start time`() {
        val updated = entry().startSession(sessionStart)

        assertEquals(sessionStart, updated.sessionStartTime)
        assertTrue(updated.isSessionActive)
    }

    @Test
    fun `startSession sets the state to PLAYING from any state`() {
        val finished = listOf(Accomplishment(completedOn))
        listOf(
            entry(state = State.NONE, timeSpent = PlayTime()),
            entry(state = State.BACKLOG),
            entry(state = State.PAUSED),
            entry(state = State.DROPPED),
            entry(state = State.FINISHED, completedRuns = finished)
        ).forEach { entry ->
            val updated = entry.startSession(sessionStart)

            assertEquals(State.PLAYING, updated.playStatus.state)
            assertEquals(entry.playStatus.completedRuns, updated.playStatus.completedRuns)
        }
    }

    @Test
    fun `startSession when a session is already active is rejected`() {
        assertFailsWith<IllegalStateException> {
            entryInSession().startSession(sessionStart + 1.hours)
        }
    }

    // Elapsed time

    @Test
    fun `sessionElapsedTime is the time since the session started`() {
        assertEquals(95.minutes, entryInSession().sessionElapsedTime(sessionStart + 95.minutes))
    }

    @Test
    fun `sessionElapsedTime without active session is rejected`() {
        assertFailsWith<IllegalStateException> {
            entry().sessionElapsedTime(sessionStart)
        }
    }

    @Test
    fun `sessionElapsedTime before the session started is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            entryInSession().sessionElapsedTime(sessionStart - 1.minutes)
        }
    }

    // Short sessions

    @Test
    fun `isShortSession holds while less than SHORT_SESSION elapsed`() {
        val entry = entryInSession()
        assertTrue(entry.isShortSession(sessionStart))
        assertTrue(entry.isShortSession(sessionStart + CollectionEntry.SHORT_SESSION - 1.seconds))
    }

    @Test
    fun `isShortSession does not hold once SHORT_SESSION elapsed`() {
        val entry = entryInSession()
        assertFalse(entry.isShortSession(sessionStart + CollectionEntry.SHORT_SESSION))
        assertFalse(entry.isShortSession(sessionStart + 2.hours))
    }

    @Test
    fun `isShortSession without active session is rejected`() {
        assertFailsWith<IllegalStateException> {
            entry().isShortSession(sessionStart)
        }
    }

    @Test
    fun `isShortSession before the session started is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            entryInSession().isShortSession(sessionStart - 1.minutes)
        }
    }

    // Long sessions

    @Test
    fun `isLongSession does not hold while less than LONG_SESSION elapsed`() {
        val entry = entryInSession()
        assertFalse(entry.isLongSession(sessionStart))
        assertFalse(entry.isLongSession(sessionStart + CollectionEntry.LONG_SESSION - 1.seconds))
    }

    @Test
    fun `isLongSession holds once LONG_SESSION elapsed`() {
        val entry = entryInSession()
        assertTrue(entry.isLongSession(sessionStart + CollectionEntry.LONG_SESSION))
        assertTrue(entry.isLongSession(sessionStart + 10.hours))
    }

    @Test
    fun `isLongSession without active session is rejected`() {
        assertFailsWith<IllegalStateException> {
            entry().isLongSession(sessionStart)
        }
    }

    @Test
    fun `isLongSession before the session started is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            entryInSession().isLongSession(sessionStart - 1.minutes)
        }
    }

    // Ending sessions

    @Test
    fun `endSession at a given time adds the elapsed time and ends the session`() {
        // Act
        val updated = entryInSession().endSession(now = sessionStart + 95.minutes)

        // Assert
        assertEquals(PlayTime(11, 35), updated.playStatus.timeSpent)
        assertFalse(updated.isSessionActive)
        assertEquals(State.PLAYING, updated.playStatus.state)
    }

    @Test
    fun `endSession with a given duration adds it instead of the elapsed time`() {
        // Act
        val updated = entryInSession().endSession(playedFor = 2.hours)

        // Assert
        assertEquals(PlayTime(12, 0), updated.playStatus.timeSpent)
        assertFalse(updated.isSessionActive)
    }

    @Test
    fun `endSession with a zero duration ends the session without adding time`() {
        val updated = entryInSession().endSession(playedFor = Duration.ZERO)

        assertEquals(PlayTime(10, 0), updated.playStatus.timeSpent)
        assertFalse(updated.isSessionActive)
    }

    @Test
    fun `endSession with a negative duration is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            entryInSession().endSession(playedFor = (-1).minutes)
        }
    }

    @Test
    fun `endSession before the session started is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            entryInSession().endSession(now = sessionStart - 1.minutes)
        }
    }

    @Test
    fun `endSession without active session has no effect`() {
        val entry = entry()

        assertEquals(entry, entry.endSession(now = sessionStart))
        assertEquals(entry, entry.endSession(playedFor = 1.hours))
    }

    @Test
    fun `ending a session twice adds the elapsed time only once`() {
        // Act
        val updated = entryInSession()
            .endSession(now = sessionStart + 1.hours)
            .endSession(now = sessionStart + 2.hours)

        // Assert
        assertEquals(PlayTime(11, 0), updated.playStatus.timeSpent)
        assertFalse(updated.isSessionActive)
    }

    @Test
    fun `endSession with a negative duration is rejected even without active session`() {
        assertFailsWith<IllegalArgumentException> {
            entry().endSession(playedFor = (-1).minutes)
        }
    }

    @Test
    fun `ending the session allows finishing the game`() {
        val updated = entryInSession()
            .endSession(now = sessionStart + 1.hours)
            .addRun(completedOn, today)

        assertEquals(State.FINISHED, updated.playStatus.state)
        assertEquals(PlayTime(11, 0), updated.playStatus.timeSpent)
    }

    // Cancelling sessions

    @Test
    fun `cancelSession ends the session without adding time`() {
        val updated = entryInSession().cancelSession()

        assertFalse(updated.isSessionActive)
        assertEquals(PlayTime(10, 0), updated.playStatus.timeSpent)
        assertEquals(State.PLAYING, updated.playStatus.state)
    }

    @Test
    fun `cancelSession without active session has no effect`() {
        val entry = entry()

        assertEquals(entry, entry.cancelSession())
    }
}
