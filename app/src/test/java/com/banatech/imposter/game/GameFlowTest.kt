package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameFlowTest {

    private val r = Random(7)

    @Test fun distributionAdvancesOnlyFromExpectedIndex() {
        var g = GameEngine.newGame(names(3), 1, false, samplePair, r)
        assertSame(g, GameEngine.confirmMemorized(g, 1, r))
        g = GameEngine.confirmMemorized(g, 0, r)
        assertEquals(Phase.Distribution(1), g.phase)
        assertSame(g, GameEngine.confirmMemorized(g, 0, r)) // double tap
        g = GameEngine.confirmMemorized(g, 1, r)
        g = GameEngine.confirmMemorized(g, 2, r)
        val phase = g.phase as Phase.Round
        assertEquals(1, phase.number)
        assertEquals(setOf(0, 1, 2), phase.order.toSet())
        assertSame(g, GameEngine.confirmMemorized(g, 2, r))
    }

    @Test fun speakingOrderExcludesEliminatedStartsRandomlyAndWraps() {
        val g = gameOf("CCICCC").let { s ->
            s.copy(players = s.players.map { if (it.id == 1 || it.id == 4) it.copy(eliminated = true) else it })
        }
        val active = listOf(0, 2, 3, 5)
        val firsts = mutableSetOf<Int>()
        repeat(80) { seed ->
            val order = GameEngine.speakingOrder(g.players, Random(seed))
            assertEquals(4, order.size)
            val start = active.indexOf(order.first())
            assertEquals(active.drop(start) + active.take(start), order)
            firsts += order.first()
        }
        assertEquals(active.toSet(), firsts)
    }

    @Test fun openVoteGuarded() {
        val g = gameOf("CCCI", Phase.Round(2, listOf(0, 1, 2, 3)))
        assertSame(g, GameEngine.openVote(g, 1))
        val v = GameEngine.openVote(g, 2)
        assertEquals(Phase.Vote(2), v.phase)
        assertSame(v, GameEngine.openVote(v, 2))
    }

    @Test fun tieKeepsEveryoneAndStartsNextRound() {
        val g = gameOf("CCCI", Phase.Vote(1))
        val t = GameEngine.declareTie(g, 1, r)
        assertTrue(t.players.none { it.eliminated })
        val phase = t.phase as Phase.Round
        assertEquals(2, phase.number)
        assertEquals(setOf(0, 1, 2, 3), phase.order.toSet())
        assertSame(t, GameEngine.declareTie(t, 1, r))
        assertSame(g, GameEngine.declareTie(g, 2, r))
    }

    @Test fun eliminateOnlyFromVoteAndOnlyActive() {
        val round = gameOf("CCCI", Phase.Round(1, listOf(0, 1, 2, 3)))
        assertSame(round, GameEngine.eliminate(round, 1, 0))
        val vote = gameOf("CCCI", Phase.Vote(1))
        assertSame(vote, GameEngine.eliminate(vote, 2, 0)) // wrong round
        assertSame(vote, GameEngine.eliminate(vote, 1, 99)) // unknown id
        val e = GameEngine.eliminate(vote, 1, 0)
        assertEquals(Phase.Eliminated(0, 1), e.phase)
        assertTrue(e.player(0).eliminated)
        assertSame(e, GameEngine.eliminate(e, 1, 1)) // double tap
        val alreadyOut = vote.copy(players = vote.players.map { if (it.id == 0) it.copy(eliminated = true) else it })
        assertSame(alreadyOut, GameEngine.eliminate(alreadyOut, 1, 0))
    }

    @Test fun continueAfterEliminationGuardedAndNextRoundExcludesEliminated() {
        val e = GameEngine.eliminate(gameOf("CCCCI"), 1, 0)
        assertSame(e, GameEngine.continueAfterElimination(e, 1, r))
        val next = GameEngine.continueAfterElimination(e, 0, r)
        val phase = next.phase as Phase.Round
        assertEquals(2, phase.number)
        assertEquals(setOf(1, 2, 3, 4), phase.order.toSet())
        assertSame(next, GameEngine.continueAfterElimination(next, 0, r))
    }

    @Test fun roundNumberAfterTieThenElimination() {
        var g = gameOf("CCCCCI", Phase.Vote(1))
        g = GameEngine.declareTie(g, 1, r) // round 2
        g = GameEngine.openVote(g, 2)
        g = GameEngine.eliminate(g, 2, 0)
        g = GameEngine.continueAfterElimination(g, 0, r)
        assertEquals(3, (g.phase as Phase.Round).number) // always increases
    }

    @Test fun fullGameCiviliansWin() {
        var g = GameEngine.newGame(names(5), 1, false, samplePair, Random(11))
        for (i in 0 until 5) g = GameEngine.confirmMemorized(g, i, r)
        val imposter = g.players.first { it.role == Role.IMPOSTER }.id
        g = GameEngine.openVote(g, 1)
        g = GameEngine.eliminate(g, 1, imposter)
        g = GameEngine.continueAfterElimination(g, imposter, r)
        assertEquals(Phase.Finished(Winner.CIVILIANS), g.phase)
    }
}
