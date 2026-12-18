package com.banatech.imposter.game

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Pure JSON (de)serialization of persisted values. Decoders never throw: bad data -> null. */
object GameCodec {

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private val pairsSerializer = ListSerializer(WordPair.serializer())
    private val keysSerializer = SetSerializer(String.serializer())

    fun encodeGame(state: GameState): String = json.encodeToString(GameState.serializer(), state)
    fun decodeGame(text: String?): GameState? = decode(text, GameState.serializer())?.takeIf { isConsistent(it) }

    fun encodeSetup(draft: SetupDraft): String = json.encodeToString(SetupDraft.serializer(), draft)
    fun decodeSetup(text: String?): SetupDraft? = decode(text, SetupDraft.serializer())

    fun encodePairs(pairs: List<WordPair>): String = json.encodeToString(pairsSerializer, pairs)
    fun decodePairs(text: String?): List<WordPair>? = decode(text, pairsSerializer)

    fun encodeKeys(keys: Set<String>): String = json.encodeToString(keysSerializer, keys)
    fun decodeKeys(text: String?): Set<String>? = decode(text, keysSerializer)

    private fun <T> decode(text: String?, serializer: KSerializer<T>): T? {
        if (text.isNullOrBlank()) return null
        return try {
            json.decodeFromString(serializer, text)
        } catch (_: Exception) {
            null
        }
    }

    /** Rejects decoded states that would crash the UI or the engine. */
    private fun isConsistent(s: GameState): Boolean {
        if (s.players.isEmpty()) return false
        val ids = s.players.map { it.id }
        if (ids.toSet().size != ids.size) return false
        return when (val p = s.phase) {
            is Phase.Distribution -> p.index in s.players.indices
            is Phase.Round -> p.order.all { it in ids }
            is Phase.Vote -> true
            is Phase.Eliminated -> p.playerId in ids
            is Phase.BlankGuess -> p.playerId in ids
            is Phase.Finished -> true
        }
    }
}
