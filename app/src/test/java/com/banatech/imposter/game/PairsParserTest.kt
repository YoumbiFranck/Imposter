package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairsParserTest {

    @Test fun parsesKotlinxFormat() {
        val list = PairsParser.parse("""[{"a":"Bobolo","b":"Miondo","category":"FOOD"}]""")
        assertEquals(listOf(WordPair("Bobolo", "Miondo", Category.FOOD)), list)
    }

    @Test fun validatorCatchesProblems() {
        assertTrue(PairsParser.validate(listOf(WordPair("a", "b", Category.FOOD))).isEmpty())
        assertEquals(1, PairsParser.validate(listOf(WordPair(" ", "b", Category.FOOD))).size)
        assertEquals(1, PairsParser.validate(listOf(WordPair("Pain", "pain", Category.FOOD))).size)
        assertEquals(1, PairsParser.validate(listOf(WordPair("a", "b", Category.CUSTOM))).size)
        assertEquals(1, PairsParser.validate(listOf(WordPair("a ", "b", Category.FOOD))).size)
        val dup = PairsParser.validate(listOf(WordPair("A", "B", Category.FOOD), WordPair("b", "a", Category.DAILY)))
        assertEquals(1, dup.size)
    }

    @Test fun parseOrEmptyIsLenient() {
        assertTrue(PairsParser.parseOrEmpty("garbage").isEmpty())
        val list = PairsParser.parseOrEmpty(
            """[{"a":"A","b":"B","category":"FOOD"},{"a":"B","b":"A","category":"FOOD"},{"a":"x","b":"X","category":"FOOD"}]""",
        )
        assertEquals(1, list.size)
    }
}
