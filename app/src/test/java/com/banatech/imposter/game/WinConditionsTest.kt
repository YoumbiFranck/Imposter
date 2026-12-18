package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class WinConditionsTest {

    private val r = Random(5)

    /** Eliminates [id] from a Vote(1) game and continues. */
    private fun eliminateAndContinue(g: GameState, id: Int): GameState =
        GameEngine.continueAfterElimination(GameEngine.eliminate(g, 1, id), id, r)

    private fun out(g: GameState, vararg ids: Int) =
        g.copy(players = g.players.map { if (it.id in ids) it.copy(eliminated = true) else it })

    @Test fun civiliansWinWhenNoImposterAndNoBlank() {
        assertEquals(Phase.Finished(Winner.CIVILIANS), eliminateAndContinue(gameOf("CCCI"), 3).phase)
        assertEquals(Phase.Finished(Winner.CIVILIANS), eliminateAndContinue(out(gameOf("CCCCIIB"), 4, 6), 5).phase)
    }

    @Test fun impostersWinAtParity() {
        // 4 players, 1 imposter: eliminate a civilian -> 1 imp vs 2 others: continue
        val g1 = eliminateAndContinue(gameOf("CCCI"), 0)
        assertEquals(true, g1.phase is Phase.Round)
        // then another civilian -> 1 vs 1 -> imposters
        val g2 = GameEngine.eliminate(GameEngine.openVote(g1, 2), 2, 1)
        assertEquals(Phase.Finished(Winner.IMPOSTERS), GameEngine.continueAfterElimination(g2, 1, r).phase)
    }

    @Test fun blankCountsAmongNonImposters() {
        // C C I B, eliminate a civilian: 1 imposter vs (1 civilian + blank) = 2 -> continue
        assertEquals(true, eliminateAndContinue(gameOf("CCIB"), 0).phase is Phase.Round)
        // C I I B C C, eliminate civilian -> 2 imp vs 3 others -> continue; another -> 2 vs 2 -> imposters
        val g = out(gameOf("CIIBCC"), 0)
        assertEquals(Phase.Finished(Winner.IMPOSTERS), eliminateAndContinue(g, 4).phase)
    }

    @Test fun allImpostersOutButBlankActiveContinues() {
        val g = eliminateAndContinue(gameOf("CCCIB"), 3)
        assertEquals(true, g.phase is Phase.Round)
        assertEquals(setOf(0, 1, 2, 4), (g.phase as Phase.Round).order.toSet())
    }

    @Test fun blankAloneWins() {
        val players = out(gameOf("CB"), 0).players
        assertEquals(Winner.BLANK, GameEngine.winner(players))
    }

    @Test fun winnerTable() {
        assertNull(GameEngine.winner(gameOf("CCCI").players))
        assertNull(GameEngine.winner(gameOf("CCIB").players))
        assertEquals(Winner.IMPOSTERS, GameEngine.winner(gameOf("CI").players))
        assertEquals(Winner.IMPOSTERS, GameEngine.winner(gameOf("BI").players))
        assertEquals(Winner.CIVILIANS, GameEngine.winner(gameOf("CC").players))
        assertNull(GameEngine.winner(gameOf("CCB").players))
    }

    // ---- blank guess priority

    @Test fun eliminatedBlankGuessesBeforeAnyWinCheck() {
        // C I B: eliminating the blank leaves 1 imposter vs 1 civilian (imposters would win), still BlankGuess first.
        val e = GameEngine.eliminate(gameOf("CCIB"), 1, 3)
        val g = GameEngine.continueAfterElimination(e, 3, r)
        assertEquals(Phase.BlankGuess(3, 1), g.phase)
    }

    @Test fun blankCorrectGuessWins() {
        val g = GameEngine.continueAfterElimination(GameEngine.eliminate(gameOf("CCCIB"), 1, 4), 4, r)
        assertEquals(Phase.Finished(Winner.BLANK), GameEngine.blankGuessResult(g, 4, true, r).phase)
    }

    @Test fun blankWrongGuessThenCiviliansWin() {
        // imposter already out; blank eliminated -> wrong guess -> civilians
        val start = out(gameOf("CCCIB"), 3)
        val g = GameEngine.continueAfterElimination(GameEngine.eliminate(start, 1, 4), 4, r)
        assertEquals(Phase.BlankGuess(4, 1), g.phase)
        assertEquals(Phase.Finished(Winner.CIVILIANS), GameEngine.blankGuessResult(g, 4, false, r).phase)
    }

    @Test fun blankWrongGuessThenImpostersWin() {
        val start = out(gameOf("CCIB"), 0)
        val g = GameEngine.continueAfterElimination(GameEngine.eliminate(start, 1, 3), 3, r)
        assertEquals(Phase.BlankGuess(3, 1), g.phase)
        assertEquals(Phase.Finished(Winner.IMPOSTERS), GameEngine.blankGuessResult(g, 3, false, r).phase)
    }

    @Test fun blankWrongGuessThenContinue() {
        val g = GameEngine.continueAfterElimination(GameEngine.eliminate(gameOf("CCCCIB"), 1, 5), 5, r)
        val next = GameEngine.blankGuessResult(g, 5, false, r)
        val phase = next.phase as Phase.Round
        assertEquals(2, phase.number)
        assertEquals(setOf(0, 1, 2, 3, 4), phase.order.toSet())
    }

    @Test fun blankGuessGuarded() {
        val g = GameEngine.continueAfterElimination(GameEngine.eliminate(gameOf("CCCCIB"), 1, 5), 5, r)
        assertEquals(g, GameEngine.blankGuessResult(g, 4, true, r))
        val done = GameEngine.blankGuessResult(g, 5, true, r)
        assertEquals(done, GameEngine.blankGuessResult(done, 5, false, r))
    }
}
