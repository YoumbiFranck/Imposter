package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AssignmentTest {

    @Test fun rolesAndWords() {
        for (seed in 0 until 50) {
            val g = GameEngine.newGame(names(8), 2, true, samplePair, Random(seed))
            assertEquals(Phase.Distribution(0), g.phase)
            assertEquals((0 until 8).toList(), g.players.map { it.id })
            assertEquals(names(8), g.players.map { it.name })
            val civ = g.players.filter { it.role == Role.CIVILIAN }
            val imp = g.players.filter { it.role == Role.IMPOSTER }
            val blank = g.players.filter { it.role == Role.BLANK }
            assertEquals(5, civ.size)
            assertEquals(2, imp.size)
            assertEquals(1, blank.size)
            assertTrue(civ.all { it.word == g.civilianWord })
            assertTrue(imp.all { it.word == g.imposterWord })
            assertNull(blank.single().word)
            assertEquals(setOf("Bobolo", "Miondo"), setOf(g.civilianWord, g.imposterWord))
            assertEquals(samplePair.key, g.pairKey)
            assertTrue(g.players.none { it.eliminated })
        }
    }

    @Test fun noBlankWhenDisabled() {
        val g = GameEngine.newGame(names(5), 2, false, samplePair, Random(1))
        assertTrue(g.players.none { it.role == Role.BLANK })
    }

    @Test fun civilianWordVariesAcrossSeeds() {
        val words = (0 until 40).map { GameEngine.newGame(names(4), 1, false, samplePair, Random(it)).civilianWord }.toSet()
        assertEquals(setOf("Bobolo", "Miondo"), words)
    }

    @Test fun rolesAreShuffled() {
        val imposterPositions = (0 until 60).map { seed ->
            GameEngine.newGame(names(5), 1, false, samplePair, Random(seed)).players.indexOfFirst { it.role == Role.IMPOSTER }
        }.toSet()
        assertEquals((0 until 5).toSet(), imposterPositions)
    }
}
