package app.olauncher.helper

import kotlin.random.Random

/**
 * A multiplication just past the times tables: easy enough for a grown-up to do in their head,
 * and usually learned around age 10.
 */
data class MathChallenge(val left: Int, val right: Int) {

    fun accepts(input: CharSequence): Boolean = input.toString().trim().toIntOrNull() == left * right

    companion object {
        private val all = (13..24).filter { it != 20 }.flatMap { left -> (6..9).map { MathChallenge(left, it) } }

        /** A question other than [previous], so a miss never gets a second go at the same one. */
        fun next(previous: MathChallenge? = null, random: Random = Random): MathChallenge =
            (all - setOfNotNull(previous)).random(random)
    }
}

/** Makes guessing slow: [MAX_MISSES] wrong answers in a row bring a [COOL_DOWN_MS] pause. */
class AttemptLimiter(private val now: () -> Long) {
    private var misses = 0
    private var blockedUntil: Long? = null

    /** How long the pause still lasts, or 0 when another try is allowed. */
    val remainingMs: Long get() = blockedUntil?.let { (it - now()).coerceAtLeast(0) } ?: 0

    fun miss() {
        if (++misses < MAX_MISSES) return
        misses = 0
        blockedUntil = now() + COOL_DOWN_MS
    }

    fun pass() {
        misses = 0
    }

    companion object {
        const val MAX_MISSES = 3
        const val COOL_DOWN_MS = 30_000L
    }
}
