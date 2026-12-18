package com.banatech.imposter.game

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object PairsParser {

    private val json = Json { ignoreUnknownKeys = true }

    /** Parses the pairs.json content (JSON array of [WordPair]). Throws on malformed JSON. */
    fun parse(text: String): List<WordPair> =
        json.decodeFromString(ListSerializer(WordPair.serializer()), text)

    /** Like [parse] but returns an empty list on any error, keeping only individually valid pairs. */
    fun parseOrEmpty(text: String): List<WordPair> =
        runCatching { parse(text) }.getOrDefault(emptyList())
            .filter { isValidPair(it) && it.category != Category.CUSTOM }
            .distinctBy { it.key }

    fun isValidPair(pair: WordPair): Boolean {
        val a = pair.a.trim()
        val b = pair.b.trim()
        return a.isNotEmpty() && b.isNotEmpty() && !a.equals(b, ignoreCase = true)
    }

    /** Returns the list of problems found in a built-in pairs list (empty = valid). */
    fun validate(pairs: List<WordPair>): List<String> {
        val errors = mutableListOf<String>()
        val keys = HashSet<String>()
        pairs.forEachIndexed { i, p ->
            if (p.a.isBlank() || p.b.isBlank()) errors += "#$i: mot vide"
            else if (p.a.trim().equals(p.b.trim(), ignoreCase = true)) errors += "#$i: mots identiques (${p.a})"
            else if (p.a != p.a.trim() || p.b != p.b.trim()) errors += "#$i: espaces superflus"
            if (p.category == Category.CUSTOM) errors += "#$i: catégorie CUSTOM interdite"
            if (!keys.add(p.key)) errors += "#$i: doublon (${p.key})"
        }
        return errors
    }
}
