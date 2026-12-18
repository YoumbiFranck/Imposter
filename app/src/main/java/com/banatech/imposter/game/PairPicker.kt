package com.banatech.imposter.game

import kotlin.random.Random

/** Result of a pick: the chosen pair and the updated set of already used pair keys. */
data class PickResult(val pair: WordPair, val usedKeys: Set<String>)

object PairPicker {

    /**
     * Picks a random pair among [pairs] whose category is in [selected], avoiding keys in [usedKeys]
     * until every candidate has been played; then the candidates' keys are forgotten and the cycle restarts.
     * Returns null when there is no candidate.
     */
    fun pick(
        pairs: List<WordPair>,
        selected: Set<Category>,
        usedKeys: Set<String>,
        random: Random,
    ): PickResult? {
        val candidates = pairs.filter { it.category in selected }.distinctBy { it.key }
        if (candidates.isEmpty()) return null
        val fresh = candidates.filter { it.key !in usedKeys }
        val base: Set<String>
        val pool: List<WordPair>
        if (fresh.isNotEmpty()) {
            base = usedKeys
            pool = fresh
        } else {
            val candidateKeys = candidates.map { it.key }.toSet()
            base = usedKeys - candidateKeys
            pool = candidates
        }
        val pair = pool[random.nextInt(pool.size)]
        return PickResult(pair, base + pair.key)
    }
}
