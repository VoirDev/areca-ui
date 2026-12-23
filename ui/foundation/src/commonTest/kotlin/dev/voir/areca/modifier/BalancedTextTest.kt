package dev.voir.areca.modifier

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BalancedTextTest {
    @Test
    fun `a lone last word is joined by others`() {
        val words = listOf(6, 8, 1, 6, 2, 4, 2)
        assertEquals(listOf(6, 8, 1, 6, 2, 4).lineWidth(), words.wrap(32).first().lineWidth())

        val width = balanced(words, fullWidth = 32)

        assertEquals(2, words.wrap(width).size)
        assertTrue(words.wrap(width).last().size > 1)
    }

    @Test
    fun `the number of lines never grows`() {
        val words = listOf(5, 3, 9, 2, 7, 4, 4, 6, 1, 8, 3, 5)
        for (fullWidth in 9..60) {
            assertEquals(words.wrap(fullWidth).size, words.wrap(balanced(words, fullWidth)).size)
        }
    }

    @Test
    fun `the longest word is never broken`() {
        assertEquals(12, balanced(listOf(12, 2), fullWidth = 14))
    }

    @Test
    fun `a word wider than the space keeps the full width`() {
        assertEquals(10, balanced(listOf(14, 3), fullWidth = 10))
    }

    private fun balanced(words: List<Int>, fullWidth: Int): Int =
        balancedWidth(longestWord = words.max(), fullWidth = fullWidth, heightAt = { words.wrap(it).size })

    /** Greedy wrapping of words given by their lengths, one space between them. */
    private fun List<Int>.wrap(width: Int): List<List<Int>> =
        fold(listOf(emptyList())) { lines, word ->
            val longer = lines.last() + word
            if (lines.last().isEmpty() || longer.lineWidth() <= width) {
                lines.dropLast(1).plusElement(longer)
            } else {
                lines.plusElement(listOf(word))
            }
        }

    private fun List<Int>.lineWidth(): Int = sum() + size - 1
}
