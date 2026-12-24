package gay.fatty.skmedia.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationTest {
    @Test
    fun tokensAlwaysIncludeCurrentAndStayInRange() {
        for (total in 1..80) {
            for (current in 0 until total) {
                val tokens = pageTokens(current, total)
                val numbers = tokens.filterNotNull()
                assertTrue("duplicate tokens for $current/$total", numbers.size == numbers.toSet().size)
                assertTrue("current missing for $current/$total", current in numbers)
                assertTrue("out of range for $current/$total", numbers.all { it in 0 until total })
                assertTrue("too many tokens for $current/$total", tokens.size <= 9)
            }
        }
    }
}
