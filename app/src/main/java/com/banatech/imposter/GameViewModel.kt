package com.banatech.imposter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.banatech.imposter.data.Storage
import com.banatech.imposter.game.Category
import com.banatech.imposter.game.GameEngine
import com.banatech.imposter.game.GameState
import com.banatech.imposter.game.MAX_PLAYERS
import com.banatech.imposter.game.PairPicker
import com.banatech.imposter.game.PairsParser
import com.banatech.imposter.game.Phase
import com.banatech.imposter.game.Role
import com.banatech.imposter.game.SetupDraft
import com.banatech.imposter.game.SetupRules
import com.banatech.imposter.game.WordPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/*
 * CONTRACT (public API used by the UI). Owned by the logic agent for the bodies;
 * public signatures below must not change without the integrator's agreement.
 */

enum class Screen { HOME, SETUP, RULES, CUSTOM_PAIRS, GAME }

data class CategoryInfo(val category: Category, val pairCount: Int)

data class UiState(
    /** true until preferences, custom pairs, saved game and pairs.json are loaded. */
    val loading: Boolean = true,
    val screen: Screen = Screen.HOME,
    val setup: SetupDraft = SetupDraft(),
    /** Categories with at least one pair (CUSTOM only if custom pairs exist). */
    val categories: List<CategoryInfo> = emptyList(),
    val customPairs: List<WordPair> = emptyList(),
    /** Short French explanation why the setup cannot start, null when startable. */
    val setupError: String? = null,
    /** Highest imposter count allowed for the current number of names and blank option (>= 1). */
    val maxImposters: Int = 1,
    /** Current game (also restored after process death). */
    val game: GameState? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val storage = Storage(application)
    private val random: Random = Random.Default
    private var builtInPairs: List<WordPair> = emptyList()
    private var usedKeys: Set<String> = emptySet()

    /** Writes are queued and executed one by one, in order, off the main thread. */
    private val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            for (write in writes) {
                runCatching { write() }
            }
        }
        viewModelScope.launch {
            val pairs = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().assets.open(PAIRS_FILE)
                        .bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.map { PairsParser.parseOrEmpty(it) }.getOrDefault(emptyList())
            }
            val stored = storage.load()
            builtInPairs = pairs
            usedKeys = stored.usedKeys
            val custom = stored.customPairs.filter { PairsParser.isValidPair(it) }
                .map { it.copy(category = Category.CUSTOM) }
                .distinctBy { it.key }
            _state.update {
                withSetup(
                    it.copy(
                        loading = false,
                        screen = Screen.HOME,
                        customPairs = custom,
                        game = stored.game,
                    ),
                    stored.setup,
                )
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun persist(write: suspend () -> Unit) {
        writes.trySend(write)
    }

    private fun categoryInfos(custom: List<WordPair>): List<CategoryInfo> {
        val counts = (builtInPairs + custom).groupingBy { it.category }.eachCount()
        return Category.entries.mapNotNull { c -> counts[c]?.takeIf { it > 0 }?.let { CategoryInfo(c, it) } }
    }

    /** Recomputes categories, max imposters (with clamping) and the setup error. */
    private fun withSetup(s: UiState, draft: SetupDraft): UiState {
        val categories = categoryInfos(s.customPairs)
        val max = SetupRules.maxImposters(draft.names.size, draft.blankEnabled)
        val clamped = draft.copy(imposterCount = draft.imposterCount.coerceIn(1, max))
        val error = SetupRules.validate(clamped, categories.map { it.category }.toSet())
        return s.copy(setup = clamped, categories = categories, maxImposters = max, setupError = error)
    }

    private fun updateSetup(transform: (SetupDraft) -> SetupDraft) {
        if (_state.value.loading) return
        val before = _state.value.setup
        _state.update { withSetup(it, transform(it.setup)) }
        val after = _state.value.setup
        if (after != before) persist { storage.saveSetup(after) }
    }

    private fun updateGame(transform: (GameState) -> GameState) {
        val current = _state.value.game ?: return
        val next = transform(current)
        if (next === current) return
        _state.update { it.copy(game = next) }
        persist { storage.saveGame(next) }
    }

    private fun allPairs(s: UiState): List<WordPair> = builtInPairs + s.customPairs

    private fun newGame(
        names: List<String>,
        imposters: Int,
        blank: Boolean,
        categories: Set<Category>,
    ): GameState? {
        val pick = PairPicker.pick(allPairs(_state.value), categories, usedKeys, random) ?: return null
        usedKeys = pick.usedKeys
        val keys = usedKeys
        persist { storage.saveUsedKeys(keys) }
        return GameEngine.newGame(names, imposters, blank, pick.pair, random)
    }

    // ---------------------------------------------------------------- navigation

    fun navigate(screen: Screen) {
        if (screen == Screen.GAME || _state.value.loading) return
        _state.update { it.copy(screen = screen) }
    }

    // ---------------------------------------------------------------- setup

    fun addPlayer(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        updateSetup { if (it.names.size >= MAX_PLAYERS) it else it.copy(names = it.names + trimmed) }
    }

    fun renamePlayer(index: Int, name: String) = updateSetup {
        if (index !in it.names.indices) it
        else it.copy(names = it.names.toMutableList().also { l -> l[index] = name })
    }

    fun removePlayer(index: Int) = updateSetup {
        if (index !in it.names.indices) it
        else it.copy(names = it.names.toMutableList().also { l -> l.removeAt(index) })
    }

    fun setImposterCount(count: Int) = updateSetup { it.copy(imposterCount = count) }

    fun setBlankEnabled(enabled: Boolean) = updateSetup { it.copy(blankEnabled = enabled) }

    fun toggleCategory(category: Category) = updateSetup {
        val cats = if (category in it.categories) it.categories - category else it.categories + category
        it.copy(categories = cats)
    }

    fun addCustomPair(a: String, b: String): String? {
        val s = _state.value
        if (s.loading) return "Chargement en cours, réessaie."
        val wa = a.trim()
        val wb = b.trim()
        if (wa.isEmpty() || wb.isEmpty()) return "Écris les deux mots."
        if (wa.equals(wb, ignoreCase = true)) return "Les deux mots doivent être différents."
        val pair = WordPair(wa, wb, Category.CUSTOM)
        if (allPairs(s).any { it.key == pair.key }) return "Cette paire existe déjà."
        val custom = s.customPairs + pair
        val first = s.customPairs.isEmpty()
        _state.update { st ->
            val withPairs = st.copy(customPairs = custom)
            val draft = if (first) st.setup.copy(categories = st.setup.categories + Category.CUSTOM) else st.setup
            withSetup(withPairs, draft)
        }
        val setup = _state.value.setup
        persist { storage.saveCustomPairs(custom) }
        if (first) persist { storage.saveSetup(setup) }
        return null
    }

    fun removeCustomPair(pair: WordPair) {
        val s = _state.value
        if (s.loading) return
        val custom = s.customPairs.filter { it.key != pair.key }
        if (custom.size == s.customPairs.size) return
        val dropCategory = custom.isEmpty() && Category.CUSTOM in s.setup.categories
        _state.update { st ->
            val draft = if (dropCategory) st.setup.copy(categories = st.setup.categories - Category.CUSTOM) else st.setup
            withSetup(st.copy(customPairs = custom), draft)
        }
        val setup = _state.value.setup
        persist { storage.saveCustomPairs(custom) }
        if (dropCategory) persist { storage.saveSetup(setup) }
    }

    // ---------------------------------------------------------------- game lifecycle

    fun startGame() {
        val s = _state.value
        if (s.loading || s.setupError != null) return
        val d = s.setup
        val game = newGame(d.names.map { it.trim() }, d.imposterCount, d.blankEnabled, d.categories) ?: return
        _state.update { it.copy(game = game, screen = Screen.GAME) }
        persist { storage.saveGame(game) }
    }

    fun resumeGame() {
        val s = _state.value
        if (s.loading || s.game == null) return
        _state.update { it.copy(screen = Screen.GAME) }
    }

    fun confirmMemorized(index: Int) = updateGame { GameEngine.confirmMemorized(it, index, random) }
    fun openVote(roundNumber: Int) = updateGame { GameEngine.openVote(it, roundNumber) }
    fun declareTie(roundNumber: Int) = updateGame { GameEngine.declareTie(it, roundNumber, random) }
    fun eliminate(roundNumber: Int, playerId: Int) = updateGame { GameEngine.eliminate(it, roundNumber, playerId) }
    fun continueAfterElimination(playerId: Int) =
        updateGame { GameEngine.continueAfterElimination(it, playerId, random) }

    fun blankGuessResult(playerId: Int, correct: Boolean) =
        updateGame { GameEngine.blankGuessResult(it, playerId, correct, random) }

    fun replaySamePlayers() {
        val s = _state.value
        val old = s.game ?: return
        if (old.phase !is Phase.Finished) return
        val game = newGame(
            names = old.players.map { it.name },
            imposters = old.players.count { it.role == Role.IMPOSTER },
            blank = old.players.any { it.role == Role.BLANK },
            categories = s.setup.categories.ifEmpty { Category.entries.toSet() },
        ) ?: return
        _state.update { it.copy(game = game, screen = Screen.GAME) }
        persist { storage.saveGame(game) }
    }

    fun quitGame() {
        if (_state.value.loading) return
        _state.update { it.copy(game = null, screen = Screen.HOME) }
        persist { storage.saveGame(null) }
    }

    private companion object {
        const val PAIRS_FILE = "pairs.json"
    }
}
