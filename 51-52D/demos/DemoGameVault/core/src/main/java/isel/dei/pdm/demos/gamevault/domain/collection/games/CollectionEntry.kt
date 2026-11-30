package isel.dei.pdm.demos.gamevault.domain.collection.games

import isel.dei.pdm.demos.gamevault.domain.NonBlankString
import isel.dei.pdm.demos.gamevault.domain.collection.platforms.Platform
import isel.dei.pdm.demos.gamevault.domain.collection.platforms.distinctGamePlatforms
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Represents an entry in the user's game collection.
 * An entry consists of a game, the platforms it's owned on, its playing status,
 * and the date it was added to the collection.
 *
 * The collection has at most one entry per game, and at most one active play session overall
 * (the user does not play two games at the same time). Both rules involve several entries, so
 * they are enforced by the collection's repository, not by this class.
 *
 * The user may own the game on several platforms (e.g. bought for the PS5 and for the PC). The
 * play status is the game's, regardless of the platforms it is played on. Games are oblivious of
 * the platforms' versions (see [Platform.isSameGamePlatformAs]): a game owned on the PS5 Slim is
 * owned on the PS5, whatever its version.
 *
 * Play time is logged through play sessions: starting a session registers its start time, and
 * ending it adds the elapsed time to the time spent playing. Only the total is kept. Play time
 * may also be added directly (e.g. if the user forgot to start a session), or corrected.
 *
 * Accomplishments (i.e. completed runs and the platinum) may be dated, in which case the date must
 * be plausible (see [isValidAccomplishmentDate]): not after the current date, nor before the game's
 * release date, if known. The current date depends on the user's time zone, so it is given.
 *
 * While a play session is active, the play status cannot be changed, other than by ending the
 * session (see [canBeChanged]). The user's notes are the exception: they can always be changed
 * (e.g. to write down where they stopped, while playing).
 *
 * The user's notes are the entry's, as they are about the user's play (e.g. where they stopped),
 * not about the game, whose information is kept apart (see [GameDetails]).
 *
 * @property game The catalog game entry.
 * @property platforms The platforms the game is owned on, in no particular order. There is
 * at least one, and no two of them are versions of the same platform (see [isOwnedOn]). Each one
 * is the version of the collection through which the game was registered as owned on the
 * platform, which is merely a reference: its version is irrelevant.
 * @property playStatus The user's playing status for this game.
 * @property addedAt The date the game was added to the collection.
 * @property sessionStartTime The time when the current play session started, or null if no
 * session is active. While a session is active, the game is in the PLAYING state.
 * @property notes The user's personal notes about their play (e.g. where they stopped), if any.
 * They have at most [MAX_NOTES_LENGTH] characters.
 */
data class CollectionEntry(
    val game: Game,
    val platforms: Set<Platform>,
    val playStatus: PlayStatus = PlayStatus(),
    val addedAt: Instant = Clock.System.now(),
    val sessionStartTime: Instant? = null,
    val notes: NonBlankString? = null
) {
    init {
        require(platforms.isNotEmpty()) { "The game must be owned on at least one platform" }
        require(platforms.toList().distinctGamePlatforms().size == platforms.size) {
            "The platforms cannot include versions of the same platform"
        }
        require(sessionStartTime == null || playStatus.state == PlayStatus.State.PLAYING) {
            "Games with an active play session must be in the PLAYING state"
        }
        require(notes == null || notes.length <= MAX_NOTES_LENGTH) {
            "The notes cannot have more than $MAX_NOTES_LENGTH characters"
        }
    }

    /**
     * Whether a play session is active.
     */
    val isSessionActive: Boolean
        get() = sessionStartTime != null

    /**
     * Whether the play status can be changed (i.e. its state, play time and accomplishments), and
     * the entry removed from the collection, which they cannot while a play session is active (it
     * must be ended first). The notes can always be changed.
     */
    val canBeChanged: Boolean
        get() = !isSessionActive

    /**
     * Whether the play time can be corrected (see [correctPlayTime]): the play status must be
     * changeable (see [canBeChanged]), and the game must have been categorized, as games in the
     * NONE state have no play time (see [PlayStatus]).
     */
    val canCorrectPlayTime: Boolean
        get() = canBeChanged && playStatus.state != PlayStatus.State.NONE

    /**
     * Whether the given date can be the date of an accomplishment in the game (i.e. of a completed
     * run or of the platinum): it cannot be after the current date, nor before the game's release
     * date, if known. If the release date is after the current date (i.e. the game was not
     * released yet), no date can be.
     * @param date The date of the accomplishment.
     * @param today The current date, in the user's time zone.
     */
    fun isValidAccomplishmentDate(date: LocalDate, today: LocalDate): Boolean {
        val releaseDate = game.releaseDate
        return date <= today && (releaseDate == null || date >= releaseDate)
    }

    /**
     * Checks whether the game is owned on the given platform, regardless of its version (see
     * [Platform.isSameGamePlatformAs]). For example, a game owned on the PS5 is owned on the PS5
     * Slim.
     * @param platform The platform to check.
     */
    fun isOwnedOn(platform: Platform): Boolean =
        platforms.any { it.isSameGamePlatformAs(platform) }

    /**
     * Registers that the game is also owned on the given platform. The play status is kept, as
     * it is the game's, regardless of the platform. Has no effect if the game is already owned on
     * the platform (see [isOwnedOn]).
     * @param platform The platform the game is also owned on.
     * @return A new [CollectionEntry] owned on the platform, or this entry if it already was.
     */
    fun addPlatform(platform: Platform): CollectionEntry =
        if (isOwnedOn(platform)) this
        else copy(platforms = platforms + platform)

    /**
     * Replaces the user's notes with the given ones. Unlike the play status, they can always be
     * changed, even while a play session is active (e.g. to write down where the user stopped).
     * @param notes The new notes, or null to clear them.
     * @return A new [CollectionEntry] with the given notes.
     * @throws IllegalArgumentException If the notes have more than [MAX_NOTES_LENGTH] characters.
     */
    fun updateNotes(notes: NonBlankString?): CollectionEntry =
        copy(notes = notes)

    /**
     * Updates the state of the entry's play status. See [PlayStatus.updateState].
     * @param newState The new state to set.
     * @return A new [CollectionEntry] with the updated status.
     * @throws IllegalStateException If a session is active (see [canBeChanged]).
     * @throws IllegalArgumentException If the new state does not meet the play status
     * requirements (see [PlayStatus.updateState]).
     */
    fun updateStatus(newState: PlayStatus.State): CollectionEntry {
        checkCanBeChanged()
        return copy(playStatus = playStatus.updateState(newState))
    }

    /**
     * Adds a completed run to the play status. See [PlayStatus.addRun].
     * @param completedOn The date the run was completed, or null if unknown.
     * @param today The current date, in the user's time zone, which the run cannot be after.
     * @return A new [CollectionEntry] with the updated status.
     * @throws IllegalStateException If a session is active (see [canBeChanged]).
     * @throws IllegalArgumentException If the date is not valid (see
     * [isValidAccomplishmentDate]).
     */
    fun addRun(completedOn: LocalDate?, today: LocalDate): CollectionEntry {
        checkCanBeChanged()
        requireValidAccomplishmentDate(completedOn, today)
        return copy(playStatus = playStatus.addRun(completedOn))
    }

    /**
     * Registers the platinum in the play status. See [PlayStatus.addPlatinum].
     * @param obtainedOn The date the platinum was obtained, or null if unknown.
     * @param today The current date, in the user's time zone, which the platinum cannot be after.
     * @return A new [CollectionEntry] with the updated status.
     * @throws IllegalStateException If a session is active (see [canBeChanged]).
     * @throws IllegalArgumentException If the date is not valid (see
     * [isValidAccomplishmentDate]).
     */
    fun addPlatinum(obtainedOn: LocalDate?, today: LocalDate): CollectionEntry {
        checkCanBeChanged()
        requireValidAccomplishmentDate(obtainedOn, today)
        return copy(playStatus = playStatus.addPlatinum(obtainedOn))
    }

    /**
     * Requires the given date of an accomplishment, if known, to be valid (see
     * [isValidAccomplishmentDate]).
     * @throws IllegalArgumentException If it is not.
     */
    private fun requireValidAccomplishmentDate(date: LocalDate?, today: LocalDate) {
        require(date == null || isValidAccomplishmentDate(date, today)) {
            "Accomplishments cannot be dated after today, nor before the game's release date"
        }
    }

    /**
     * Adds the given [duration] to the total time spent playing.
     * @param duration The duration to add.
     * @return A new [CollectionEntry] with the updated status.
     * @throws IllegalStateException If a session is active (see [canBeChanged]).
     * @throws IllegalArgumentException If the resulting play time does not meet the play status
     * requirements (see [PlayStatus]).
     */
    fun addPlayTime(duration: Duration): CollectionEntry {
        checkCanBeChanged()
        return copy(playStatus = playStatus.addPlayTime(duration))
    }

    /**
     * Replaces the total time spent playing with the given one (e.g. if the user forgot to end a
     * session, or registered the time spent before adopting the app).
     * @param timeSpent The total time spent playing.
     * @return A new [CollectionEntry] with the updated status.
     * @throws IllegalStateException If the play time cannot be corrected (see
     * [canCorrectPlayTime]).
     */
    fun correctPlayTime(timeSpent: PlayTime): CollectionEntry {
        check(canCorrectPlayTime) {
            "The play time cannot be corrected while a play session is active, nor before the " +
                "game is categorized"
        }
        return copy(playStatus = playStatus.copy(timeSpent = timeSpent))
    }

    /**
     * Checks that the play status can be changed (see [canBeChanged]).
     * @throws IllegalStateException If a session is active.
     */
    private fun checkCanBeChanged() {
        check(canBeChanged) {
            "The play status cannot be changed while a play session is active"
        }
    }

    /**
     * Starts a play session at the given time. The game becomes PLAYING, whatever its state
     * (e.g. it may be resumed, or replayed).
     * @param now The current time.
     * @return A new [CollectionEntry] with the active session.
     * @throws IllegalStateException If a session is already active.
     */
    fun startSession(now: Instant): CollectionEntry {
        check(sessionStartTime == null) { "A play session is already active" }
        return copy(
            playStatus = playStatus.updateState(PlayStatus.State.PLAYING),
            sessionStartTime = now
        )
    }

    /**
     * The time elapsed since the active session started. Meant, for example, to be displayed
     * while playing, or to be suggested to the user when ending the session.
     * @param now The current time.
     * @throws IllegalStateException If no session is active.
     * @throws IllegalArgumentException If [now] is before the session's start.
     */
    fun sessionElapsedTime(now: Instant): Duration {
        val start = checkNotNull(sessionStartTime) { "No play session is active" }
        require(now >= start) { "The current time cannot be before the session's start" }
        return now - start
    }

    /**
     * Whether the active session is short, i.e. whether less than [SHORT_SESSION] elapsed since it
     * started. Short sessions may not be worth registering (e.g. if started by mistake), so the
     * user may be asked whether to register them when ending them (see [endSession] and
     * [cancelSession]).
     * @param now The current time.
     * @throws IllegalStateException If no session is active.
     * @throws IllegalArgumentException If [now] is before the session's start.
     */
    fun isShortSession(now: Instant): Boolean =
        sessionElapsedTime(now) < SHORT_SESSION

    /**
     * Whether the active session is long, i.e. whether at least [LONG_SESSION] elapsed since it
     * started. Long sessions may have been forgotten (e.g. the user stopped playing without ending
     * the session), so the user may be reminded of them.
     * @param now The current time.
     * @throws IllegalStateException If no session is active.
     * @throws IllegalArgumentException If [now] is before the session's start.
     */
    fun isLongSession(now: Instant): Boolean =
        sessionElapsedTime(now) >= LONG_SESSION

    // Ending and cancelling sessions are tolerant: if no session is active (e.g. it was already
    // ended), they have no effect, instead of failing. Repeating them is therefore harmless, and
    // the elapsed time is never added twice.

    /**
     * Ends the active session at the given time, adding the elapsed time to the time spent
     * playing. The game remains PLAYING. Has no effect if no session is active.
     * @param now The current time.
     * @return A new [CollectionEntry] without active session, or this entry if no session is
     * active.
     * @throws IllegalArgumentException If [now] is before the session's start.
     */
    fun endSession(now: Instant): CollectionEntry =
        if (!isSessionActive) this
        else endSession(playedFor = sessionElapsedTime(now))

    /**
     * Ends the active session, adding the given duration to the time spent playing, instead of
     * the elapsed time (e.g. if the user corrected it, after forgetting to end the session).
     * The game remains PLAYING. Has no effect if no session is active.
     * @param playedFor The duration of the session.
     * @return A new [CollectionEntry] without active session, or this entry if no session is
     * active.
     * @throws IllegalArgumentException If [playedFor] is negative.
     */
    fun endSession(playedFor: Duration): CollectionEntry {
        require(!playedFor.isNegative()) { "The session's duration cannot be negative" }
        if (!isSessionActive) return this
        return copy(playStatus = playStatus.addPlayTime(playedFor), sessionStartTime = null)
    }

    /**
     * Discards the active session, without adding play time (e.g. if started by mistake).
     * The game remains PLAYING. Has no effect if no session is active.
     * @return A new [CollectionEntry] without active session, or this entry if no session is
     * active.
     */
    fun cancelSession(): CollectionEntry =
        if (!isSessionActive) this
        else copy(sessionStartTime = null)

    companion object {
        /**
         * The duration below which sessions are short (see [isShortSession]).
         */
        val SHORT_SESSION: Duration = 5.minutes

        /**
         * The duration from which sessions are long (see [isLongSession]).
         */
        val LONG_SESSION: Duration = 3.hours

        /**
         * The maximum number of characters of the notes, which are meant to be short (e.g. where
         * the user stopped), rather than a journal.
         */
        const val MAX_NOTES_LENGTH: Int = 2000
    }
}
