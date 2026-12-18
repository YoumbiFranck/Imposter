package com.banatech.imposter.data

import android.content.Context
import com.banatech.imposter.game.GameCodec
import com.banatech.imposter.game.GameState
import com.banatech.imposter.game.SetupDraft
import com.banatech.imposter.game.WordPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Everything restored at launch. */
data class StoredData(
    val setup: SetupDraft,
    val customPairs: List<WordPair>,
    val usedKeys: Set<String>,
    val game: GameState?,
)

/**
 * Tiny persistence layer: JSON strings in one SharedPreferences file ("imposter").
 * All functions switch to [Dispatchers.IO]. Corrupt or unknown data falls back to defaults.
 */
class Storage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    suspend fun load(): StoredData = withContext(Dispatchers.IO) {
        StoredData(
            setup = GameCodec.decodeSetup(read(KEY_SETUP)) ?: SetupDraft(),
            customPairs = GameCodec.decodePairs(read(KEY_CUSTOM)) ?: emptyList(),
            usedKeys = GameCodec.decodeKeys(read(KEY_USED)) ?: emptySet(),
            game = GameCodec.decodeGame(read(KEY_GAME)),
        )
    }

    suspend fun saveSetup(draft: SetupDraft) = write(KEY_SETUP, GameCodec.encodeSetup(draft))
    suspend fun saveCustomPairs(pairs: List<WordPair>) = write(KEY_CUSTOM, GameCodec.encodePairs(pairs))
    suspend fun saveUsedKeys(keys: Set<String>) = write(KEY_USED, GameCodec.encodeKeys(keys))
    suspend fun saveGame(game: GameState?) = write(KEY_GAME, game?.let { GameCodec.encodeGame(it) })

    private fun read(key: String): String? = try {
        prefs.getString(key, null)
    } catch (_: Exception) {
        null
    }

    private suspend fun write(key: String, value: String?) = withContext(Dispatchers.IO) {
        val editor = prefs.edit()
        if (value == null) editor.remove(key) else editor.putString(key, value)
        editor.commit()
        Unit
    }

    private companion object {
        const val FILE = "imposter"
        const val KEY_SETUP = "setup"
        const val KEY_CUSTOM = "custom_pairs"
        const val KEY_USED = "used_keys"
        const val KEY_GAME = "game"
    }
}
