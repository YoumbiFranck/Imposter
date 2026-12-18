package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PairPickerTest {

    private val food = (1..5).map { WordPair("F$it", "G$it", Category.FOOD) }
    private val places = (1..3).map { WordPair("P$it", "Q$it", Category.PLACES) }
    private val custom = listOf(WordPair("X", "Y", Category.CUSTOM))
    private val all = food + places + custom

    @Test fun onlySelectedCategories() {
        val r = Random(3)
        repeat(30) {
            val p = PairPicker.pick(all, setOf(Category.PLACES, Category.CUSTOM), emptySet(), r)!!
            assertTrue(p.pair.category == Category.PLACES || p.pair.category == Category.CUSTOM)
        }
    }

    @Test fun noCandidates() = assertNull(PairPicker.pick(all, setOf(Category.CULTURE), emptySet(), Random(0)))

    @Test fun noRepeatBeforeExhaustionThenReset() {
        val r = Random(42)
        var used = setOf("other|key")
        val seen = mutableListOf<String>()
        repeat(food.size) {
            val res = PairPicker.pick(all, setOf(Category.FOOD), used, r)!!
            seen += res.pair.key
            used = res.usedKeys
        }
        assertEquals(food.map { it.key }.toSet(), seen.toSet())
        assertEquals(food.size, seen.size)
        // exhausted: next pick resets FOOD keys only
        val res = PairPicker.pick(all, setOf(Category.FOOD), used, r)!!
        assertEquals(setOf("other|key", res.pair.key), res.usedKeys)
        assertTrue(res.pair.category == Category.FOOD)
    }

    @Test fun usedKeysMatchReversedPairs() {
        val single = listOf(WordPair("A", "B", Category.FOOD), WordPair("C", "D", Category.FOOD))
        val used = setOf(WordPair("b", "a", Category.FOOD).key)
        repeat(10) { seed ->
            assertEquals("C", PairPicker.pick(single, setOf(Category.FOOD), used, Random(seed))!!.pair.a)
        }
    }
}
