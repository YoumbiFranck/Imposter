package com.banatech.imposter.game

/** Builds a game with explicit roles (C = civilian, I = imposter, B = blank), in the given phase. */
fun gameOf(roles: String, phase: Phase = Phase.Vote(1)): GameState {
    val players = roles.mapIndexed { i, c ->
        val role = when (c) {
            'C' -> Role.CIVILIAN
            'I' -> Role.IMPOSTER
            'B' -> Role.BLANK
            else -> error("bad role $c")
        }
        Player(
            id = i,
            name = "P$i",
            role = role,
            word = when (role) {
                Role.CIVILIAN -> "Bobolo"
                Role.IMPOSTER -> "Miondo"
                Role.BLANK -> null
            },
        )
    }
    return GameState(players, "Bobolo", "Miondo", "bobolo|miondo", phase)
}

fun names(n: Int) = List(n) { "Joueur$it" }

val samplePair = WordPair("Bobolo", "Miondo", Category.FOOD)
