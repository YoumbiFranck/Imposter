package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class GameCodecTest {

    @Test fun resumeMidGame() {
        val r = Random(9)
        var g = GameEngine.newGame(names(6), 1, true, samplePair, r)
        for (i in 0 until 6) g = GameEngine.confirmMemorized(g, i, r)
        val civilian = g.players.first { it.role == Role.CIVILIAN }.id
        g = GameEngine.openVote(g, 1)
        g = GameEngine.eliminate(g, 1, civilian)
        g = GameEngine.continueAfterElimination(g, civilian, r)
        g = GameEngine.openVote(g, (g.phase as Phase.Round).number)
        assertEquals(Phase.Vote(2), g.phase)

        val restored = GameCodec.decodeGame(GameCodec.encodeGame(g))!!
        assertEquals(g, restored)

        // continue playing: eliminate the imposter -> blank still active -> continue; then the blank.
        val imposter = restored.players.first { it.role == Role.IMPOSTER }.id
        val blank = restored.players.first { it.role == Role.BLANK }.id
        var s = GameEngine.eliminate(restored, 2, imposter)
        s = GameEngine.continueAfterElimination(s, imposter, r)
        val round = s.phase as Phase.Round
        assertEquals(3, round.number)
        s = GameEngine.openVote(s, 3)
        s = GameEngine.eliminate(s, 3, blank)
        s = GameEngine.continueAfterElimination(s, blank, r)
        assertEquals(Phase.BlankGuess(blank, 3), s.phase)
        s = GameCodec.decodeGame(GameCodec.encodeGame(s))!!
        assertEquals(Phase.Finished(Winner.CIVILIANS), GameEngine.blankGuessResult(s, blank, false, r).phase)
    }

    @Test fun everyPhaseRoundTrips() {
        val phases = listOf(
            Phase.Distribution(2), Phase.Round(3, listOf(2, 0, 1)), Phase.Vote(4),
            Phase.Eliminated(1), Phase.BlankGuess(3), Phase.Finished(Winner.BLANK),
        )
        phases.forEach { p ->
            val g = gameOf("CCIB", p)
            assertEquals(g, GameCodec.decodeGame(GameCodec.encodeGame(g)))
        }
    }

    @Test fun corruptDataGivesNull() {
        assertNull(GameCodec.decodeGame(null))
        assertNull(GameCodec.decodeGame(""))
        assertNull(GameCodec.decodeGame("{not json"))
        assertNull(GameCodec.decodeGame("""{"players":[]}"""))
        assertNull(GameCodec.decodeSetup("[1,2]"))
        assertNull(GameCodec.decodeKeys("{}"))
        assertNull(GameCodec.decodePairs("""[{"a":"x"}]"""))
        // out-of-range distribution index rejected
        assertNull(GameCodec.decodeGame(GameCodec.encodeGame(gameOf("CCI", Phase.Distribution(5)))))
    }

    @Test fun setupPairsAndKeysRoundTrip() {
        val d = SetupDraft(listOf("A", "B", "C"), 1, true, setOf(Category.FOOD, Category.CUSTOM))
        assertEquals(d, GameCodec.decodeSetup(GameCodec.encodeSetup(d)))
        val pairs = listOf(WordPair("x", "y", Category.CUSTOM))
        assertEquals(pairs, GameCodec.decodePairs(GameCodec.encodePairs(pairs)))
        assertEquals(setOf("a|b"), GameCodec.decodeKeys(GameCodec.encodeKeys(setOf("a|b"))))
    }

    @Test fun unknownCategoryInSetupDoesNotCrash() {
        // Unknown enum values are coerced/rejected, never thrown.
        GameCodec.decodeSetup("""{"names":["A"],"categories":["NOPE"]}""")
    }
}
