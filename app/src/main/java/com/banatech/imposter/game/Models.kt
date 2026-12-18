package com.banatech.imposter.game

import kotlinx.serialization.Serializable

/*
 * Shared contract between game logic, ViewModel and UI.
 * Owned by the integrator: do not change signatures without coordination.
 * Never log any value of these types (secret words and roles).
 */

@Serializable
enum class Role { CIVILIAN, IMPOSTER, BLANK }

/** Labels shown in the UI. */
fun Role.label(): String = when (this) {
    Role.CIVILIAN -> "Habitant"
    Role.IMPOSTER -> "Imposteur"
    Role.BLANK -> "Sans mot"
}

@Serializable
enum class Category(val label: String) {
    FOOD("Cuisine et boissons"),
    DAILY("Vie quotidienne"),
    PLACES("Lieux et déplacements"),
    CULTURE("Musique, sport et culture"),
    FAMILY("Famille et rencontres"),
    EXPRESSIONS("Expressions courantes"),
    CUSTOM("Mes paires"),
}

@Serializable
data class WordPair(val a: String, val b: String, val category: Category) {
    /** Order-insensitive, case-insensitive identity, used for duplicates and "already played". */
    val key: String
        get() = listOf(a.trim().lowercase(), b.trim().lowercase()).sorted().joinToString("|")
}

@Serializable
data class Player(
    val id: Int,
    val name: String,
    val role: Role,
    /** null for the BLANK player. */
    val word: String?,
    val eliminated: Boolean = false,
)

@Serializable
enum class Winner { CIVILIANS, IMPOSTERS, BLANK }

fun Winner.label(): String = when (this) {
    Winner.CIVILIANS -> "Les Habitants gagnent"
    Winner.IMPOSTERS -> "Les Imposteurs gagnent"
    Winner.BLANK -> "Le Sans mot gagne"
}

@Serializable
sealed interface Phase {
    /** Secret distribution. [index] = position in GameState.players of the player who must take the phone. */
    @Serializable
    data class Distribution(val index: Int) : Phase

    /** Clue round. [order] = ids of active players in speaking order, first one chosen randomly. */
    @Serializable
    data class Round(val number: Int, val order: List<Int>) : Phase

    /** Group votes orally; someone picks the designated player (or declares a tie). */
    @Serializable
    data class Vote(val roundNumber: Int) : Phase

    /** Role of the eliminated player is revealed (never their word while the game goes on). */
    @Serializable
    data class Eliminated(val playerId: Int, val roundNumber: Int = 0) : Phase

    /** Eliminated BLANK player tries to guess the civilians' word, before any win check. */
    @Serializable
    data class BlankGuess(val playerId: Int, val roundNumber: Int = 0) : Phase

    @Serializable
    data class Finished(val winner: Winner) : Phase
}

@Serializable
data class GameState(
    val players: List<Player>,
    val civilianWord: String,
    val imposterWord: String,
    val pairKey: String,
    val phase: Phase,
) {
    val activePlayers: List<Player> get() = players.filter { !it.eliminated }
    fun player(id: Int): Player = players.first { it.id == id }
}

/** Editable setup, persisted between launches. */
@Serializable
data class SetupDraft(
    val names: List<String> = DEFAULT_PLAYERS,
    val imposterCount: Int = 1,
    val blankEnabled: Boolean = false,
    val categories: Set<Category> = Category.entries.filter { it != Category.CUSTOM }.toSet(),
)

/** Players pre-filled on first launch (editable in the setup screen). */
val DEFAULT_PLAYERS = listOf(
    "Beatrice", "Blandine", "Drucyle", "Line",
    "Gloria Suzie", "Suzie Marcelle", "Yanick", "Junior",
)

const val MIN_PLAYERS = 3
const val MAX_PLAYERS = 20
