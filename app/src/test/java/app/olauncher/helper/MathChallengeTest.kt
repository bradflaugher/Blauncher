package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathChallengeTest {

    @Test
    fun questionsArePastTheTimesTablesAndNeverRepeatAtOnce() {
        var last = MathChallenge.next(random = Random(1))
        repeat(500) {
            val next = MathChallenge.next(last, Random(it))
            assertNotEquals(last, next)
            assertTrue(next.left in 13..24 && next.left != 20)
            assertTrue(next.right in 6..9)
            last = next
        }
    }

    @Test
    fun acceptsOnlyTheProduct() {
        val challenge = MathChallenge(17, 8)
        assertTrue(challenge.accepts("136"))
        assertTrue(challenge.accepts(" 136 "))
        assertFalse(challenge.accepts("135"))
        assertFalse(challenge.accepts(""))
        assertFalse(challenge.accepts("99999999999"))
    }

    @Test
    fun threeMissesInARowPauseTheQuestion() {
        var now = 5L
        val limiter = AttemptLimiter { now }
        repeat(2) { limiter.miss() }
        assertEquals(0, limiter.remainingMs)
        limiter.pass()
        repeat(2) { limiter.miss() }
        assertEquals(0, limiter.remainingMs)
        limiter.miss()
        assertEquals(AttemptLimiter.COOL_DOWN_MS, limiter.remainingMs)
        now += AttemptLimiter.COOL_DOWN_MS - 1
        assertEquals(1, limiter.remainingMs)
        now += 1
        assertEquals(0, limiter.remainingMs)
        limiter.miss()
        assertEquals(0, limiter.remainingMs)
    }
}
