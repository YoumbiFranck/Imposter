package com.banatech.imposter.game

import kotlin.random.Random

/**
 * Pure game rules. Every transition returns the same [GameState] instance when the action
 * does not match the current phase, so repeated taps are harmless no-ops.
 *
 * Round numbers always increase by one: after a tie or a resolved elimination
 * the next round is the previous round + 1.
 */
object GameEngine {

    /**
     * Creates a new game in Distribution(0). Players keep the order of [names] (ids 0..n-1).
     * Roles are shuffled; the civilian word is randomly [WordPair.a] or [WordPair.b].
     * Caller must have validated the setup (see [SetupRules.validate]).
     */
    fun newGame(
        names: List<String>,
        imposterCount: Int,
        blankEnabled: Boolean,
        pair: WordPair,
        random: Random,
    ): GameState {
        val n = names.size
        val blanks = if (blankEnabled) 1 else 0
        require(n >= 1 && imposterCount >= 0 && imposterCount + blanks <= n)
        val roles = (List(imposterCount) { Role.IMPOSTER } +
            List(blanks) { Role.BLANK } +
            List(n - imposterCount - blanks) { Role.CIVILIAN }).shuffled(random)
        val civilianIsA = random.nextBoolean()
        val civilianWord = (if (civilianIsA) pair.a else pair.b).trim()
        val imposterWord = (if (civilianIsA) pair.b else pair.a).trim()
        val players = names.mapIndexed { i, name ->
            val role = roles[i]
            Player(
                id = i,
                name = name.trim(),
                role = role,
                word = when (role) {
                    Role.CIVILIAN -> civilianWord
                    Role.IMPOSTER -> imposterWord
                    Role.BLANK -> null
                },
            )
        }
        return GameState(players, civilianWord, imposterWord, pair.key, Phase.Distribution(0))
    }

    /**
     * Speaking order: a random active player first, then the other active players
     * in seating (list) order, wrapping around. Eliminated players never appear.
     */
    fun speakingOrder(players: List<Player>, random: Random): List<Int> {
        val active = players.filter { !it.eliminated }
        if (active.isEmpty()) return emptyList()
        val start = random.nextInt(active.size)
        return (active.drop(start) + active.take(start)).map { it.id }
    }

    fun confirmMemorized(state: GameState, index: Int, random: Random): GameState {
        val phase = state.phase
        if (phase !is Phase.Distribution || phase.index != index) return state
        return if (index + 1 < state.players.size) {
            state.copy(phase = Phase.Distribution(index + 1))
        } else {
            state.copy(phase = Phase.Round(1, speakingOrder(state.players, random)))
        }
    }

    fun openVote(state: GameState, roundNumber: Int): GameState {
        val phase = state.phase
        if (phase !is Phase.Round || phase.number != roundNumber) return state
        return state.copy(phase = Phase.Vote(roundNumber))
    }

    /** Tie: nobody is eliminated, a new round starts. */
    fun declareTie(state: GameState, roundNumber: Int, random: Random): GameState {
        val phase = state.phase
        if (phase !is Phase.Vote || phase.roundNumber != roundNumber) return state
        return state.copy(phase = Phase.Round(roundNumber + 1, speakingOrder(state.players, random)))
    }

    fun eliminate(state: GameState, roundNumber: Int, playerId: Int): GameState {
        val phase = state.phase
        if (phase !is Phase.Vote || phase.roundNumber != roundNumber) return state
        val target = state.players.firstOrNull { it.id == playerId } ?: return state
        if (target.eliminated) return state
        return state.copy(
            players = state.players.map { if (it.id == playerId) it.copy(eliminated = true) else it },
            phase = Phase.Eliminated(playerId, roundNumber),
        )
    }

    /** An eliminated BLANK always gets its guess first (before any win check). */
    fun continueAfterElimination(state: GameState, playerId: Int, random: Random): GameState {
        val phase = state.phase
        if (phase !is Phase.Eliminated || phase.playerId != playerId) return state
        if (state.player(playerId).role == Role.BLANK) {
            return state.copy(phase = Phase.BlankGuess(playerId, phase.roundNumber))
        }
        return resolve(state, phase.roundNumber, random)
    }

    fun blankGuessResult(state: GameState, playerId: Int, correct: Boolean, random: Random): GameState {
        val phase = state.phase
        if (phase !is Phase.BlankGuess || phase.playerId != playerId) return state
        if (correct) return state.copy(phase = Phase.Finished(Winner.BLANK))
        return resolve(state, phase.roundNumber, random)
    }

    /**
     * Win check, run after every resolved elimination:
     * 1. no active imposter and the BLANK is not active -> [Winner.CIVILIANS];
     * 2. at least one active imposter and active imposters >= other active players
     *    (the BLANK counts among the others) -> [Winner.IMPOSTERS];
     * 3. edge rule: if the only remaining active player is the BLANK -> [Winner.BLANK]
     *    (e.g. BLANK and one Habitant left, the Habitant is voted out);
     * 4. otherwise null: the game continues (notably when every imposter is out
     *    but the BLANK is still active).
     */
    fun winner(players: List<Player>): Winner? {
        val active = players.filter { !it.eliminated }
        val imposters = active.count { it.role == Role.IMPOSTER }
        val blankActive = active.any { it.role == Role.BLANK }
        val others = active.size - imposters
        return when {
            imposters == 0 && !blankActive -> Winner.CIVILIANS
            imposters >= 1 && imposters >= others -> Winner.IMPOSTERS
            active.size == 1 && blankActive -> Winner.BLANK
            else -> null
        }
    }

    private fun resolve(state: GameState, roundNumber: Int, random: Random): GameState {
        val winner = winner(state.players)
        if (winner != null) return state.copy(phase = Phase.Finished(winner))
        val next = roundNumber + 1
        return state.copy(phase = Phase.Round(next, speakingOrder(state.players, random)))
    }
}
