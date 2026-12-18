package com.banatech.imposter.game

/** Pure setup validation rules. */
object SetupRules {

    /** Number of civilians for [n] players, [imposters] imposters and an optional blank. */
    fun civilians(n: Int, imposters: Int, blank: Boolean): Int = n - imposters - (if (blank) 1 else 0)

    /** Strict majority of civilians. */
    fun hasCivilianMajority(n: Int, imposters: Int, blank: Boolean): Boolean =
        civilians(n, imposters, blank) * 2 > n

    /** Largest imposter count k >= 1 keeping a strict civilian majority (1 if n < 3 or none fits). */
    fun maxImposters(n: Int, blank: Boolean): Int {
        if (n < MIN_PLAYERS) return 1
        var k = 1
        while (hasCivilianMajority(n, k + 1, blank)) k++
        return k
    }

    /**
     * Returns a short French message explaining why [draft] cannot start, or null when valid.
     * [availableCategories] = categories that currently have at least one pair.
     */
    fun validate(draft: SetupDraft, availableCategories: Set<Category>): String? {
        val names = draft.names.map { it.trim() }
        val n = names.size
        if (n < MIN_PLAYERS) return "Il faut au moins 3 joueurs."
        if (n > MAX_PLAYERS) return "20 joueurs maximum."
        if (names.any { it.isEmpty() }) return "Un prénom est vide."
        val seen = HashSet<String>()
        for (name in names) {
            if (!seen.add(name.lowercase())) return "Deux joueurs ont le même prénom : $name."
        }
        if (draft.imposterCount < 1) return "Il faut au moins 1 Imposteur."
        if (!hasCivilianMajority(n, draft.imposterCount, draft.blankEnabled)) {
            return "Trop d'Imposteurs : les Habitants doivent être plus nombreux que les autres."
        }
        if (draft.categories.none { it in availableCategories }) return "Choisis au moins une catégorie."
        return null
    }
}
