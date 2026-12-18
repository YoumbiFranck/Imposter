package com.banatech.imposter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetupRulesTest {

    private val all = Category.entries.filter { it != Category.CUSTOM }.toSet()

    private fun draft(
        names: List<String> = names(5),
        imposters: Int = 1,
        blank: Boolean = false,
        cats: Set<Category> = all,
    ) = SetupDraft(names, imposters, blank, cats)

    @Test fun validSetup() = assertNull(SetupRules.validate(draft(), all))

    @Test fun tooFewPlayers() =
        assertEquals("Il faut au moins 3 joueurs.", SetupRules.validate(draft(names = names(2)), all))

    @Test fun threePlayersOk() = assertNull(SetupRules.validate(draft(names = names(3)), all))

    @Test fun tooManyPlayers() =
        assertEquals("20 joueurs maximum.", SetupRules.validate(draft(names = names(21)), all))

    @Test fun twentyPlayersOk() = assertNull(SetupRules.validate(draft(names = names(20)), all))

    @Test fun blankName() =
        assertEquals("Un prénom est vide.", SetupRules.validate(draft(names = listOf("A", "  ", "C")), all))

    @Test fun duplicateNamesIgnoringCaseAndSpaces() = assertEquals(
        "Deux joueurs ont le même prénom : paul.",
        SetupRules.validate(draft(names = listOf("Paul", "Marie", " paul ")), all),
    )

    @Test fun zeroImposters() =
        assertEquals("Il faut au moins 1 Imposteur.", SetupRules.validate(draft(imposters = 0), all))

    @Test fun civilianMajorityRequired() {
        val msg = "Trop d'Imposteurs : les Habitants doivent être plus nombreux que les autres."
        assertEquals(msg, SetupRules.validate(draft(names = names(4), imposters = 2), all))
        assertEquals(msg, SetupRules.validate(draft(names = names(5), imposters = 2, blank = true), all))
        assertEquals(msg, SetupRules.validate(draft(names = names(3), imposters = 1, blank = true), all))
        assertNull(SetupRules.validate(draft(names = names(5), imposters = 2), all))
        assertNull(SetupRules.validate(draft(names = names(5), imposters = 1, blank = true), all))
    }

    @Test fun categoryRequired() {
        val msg = "Choisis au moins une catégorie."
        assertEquals(msg, SetupRules.validate(draft(cats = emptySet()), all))
        // selected category without pairs does not count
        assertEquals(msg, SetupRules.validate(draft(cats = setOf(Category.CUSTOM)), all))
        assertNull(SetupRules.validate(draft(cats = setOf(Category.CUSTOM)), setOf(Category.CUSTOM)))
    }

    @Test fun maxImpostersTable() {
        val expected = mapOf(
            (2 to false) to 1, (3 to false) to 1, (3 to true) to 1,
            (4 to false) to 1, (4 to true) to 1,
            (5 to false) to 2, (5 to true) to 1,
            (6 to false) to 2, (6 to true) to 1,
            (7 to false) to 3, (7 to true) to 2,
            (20 to false) to 9, (20 to true) to 8,
        )
        expected.forEach { (k, v) -> assertEquals("n=${k.first} blank=${k.second}", v, SetupRules.maxImposters(k.first, k.second)) }
    }

    @Test fun maxImpostersIsAlwaysValidWhenAnyIs() {
        for (n in 3..20) for (blank in listOf(false, true)) {
            val k = SetupRules.maxImposters(n, blank)
            if (SetupRules.hasCivilianMajority(n, 1, blank)) {
                assertNull(SetupRules.validate(draft(names = names(n), imposters = k, blank = blank), all))
                assertEquals(false, SetupRules.hasCivilianMajority(n, k + 1, blank))
            }
        }
    }
}
