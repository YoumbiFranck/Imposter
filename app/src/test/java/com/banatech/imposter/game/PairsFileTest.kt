package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PairsFileTest {

    private val pairs: List<WordPair> by lazy {
        val file = File("src/main/assets/pairs.json")
        assertTrue("pairs.json missing at ${file.absolutePath}", file.exists())
        PairsParser.parse(file.readText(Charsets.UTF_8))
    }

    @Test fun fileIsValid() = assertEquals(emptyList<String>(), PairsParser.validate(pairs))

    @Test fun atLeast120Pairs() = assertTrue("only ${pairs.size} pairs", pairs.size >= 120)

    @Test fun everyCategoryHasAtLeast10Pairs() {
        val counts = pairs.groupingBy { it.category }.eachCount()
        Category.entries.filter { it != Category.CUSTOM }.forEach {
            assertTrue("$it has ${counts[it] ?: 0} pairs", (counts[it] ?: 0) >= 10)
        }
    }
}
