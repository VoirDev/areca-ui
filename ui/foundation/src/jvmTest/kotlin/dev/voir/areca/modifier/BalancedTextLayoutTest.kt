package dev.voir.areca.modifier

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.foundation.text.TextVariant
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a real text is broken into lines and where it stands, balanced and not. */
@OptIn(ExperimentalTestApi::class)
class BalancedTextLayoutTest {
    @Test
    fun `lines come out about as long as each other`() {
        val plain = lay(balanced = false)
        val balanced = lay()

        assertEquals(plain.text.lineCount, balanced.text.lineCount)
        assertEquals(plain.text.size.height, balanced.text.size.height)
        assertTrue(balanced.unevenness() < plain.unevenness())
    }

    @Test
    fun `a text that fits on one line keeps its own width`() {
        assertEquals(
            lay(sentence = "Saved", balanced = false, fill = false).text.size,
            lay(sentence = "Saved", fill = false).text.size,
        )
    }

    @Test
    fun `a text of its own width hugs its lines`() {
        val laid = lay(fill = false)

        assertEquals(laid.text.size.width, laid.outerWidth)
    }

    @Test
    fun `a text of a fixed width stands where its alignment says`() {
        val start = lay(alignment = Alignment.Start)
        val centre = lay(alignment = Alignment.CenterHorizontally)
        val end = lay(alignment = Alignment.End)

        assertEquals(0f, start.bounds.left)
        assertEquals(end.outerWidth.toFloat(), end.bounds.right)
        assertTrue(abs(centre.bounds.left - (centre.outerWidth - centre.bounds.right)) <= 1f)
    }

    @Test
    fun `the start is the right edge when the interface reads right to left`() {
        val laid = lay(direction = LayoutDirection.Rtl)

        assertTrue(laid.bounds.left > 0f)
        assertEquals(laid.outerWidth.toFloat(), laid.bounds.right)
    }

    /**
     * A text as it was laid out.
     *
     * @property text The text's own layout.
     * @property bounds Where the text stands inside the width it takes.
     * @property outerWidth The width it takes in its parent, in pixels.
     */
    private class Laid(val text: TextLayoutResult, val bounds: Rect, val outerWidth: Int) {
        /** The difference between the longest line and the shortest, in pixels. */
        fun unevenness(): Float {
            val widths = (0 until text.lineCount).map { text.getLineRight(it) - text.getLineLeft(it) }
            return widths.max() - widths.min()
        }
    }

    private fun lay(
        sentence: String = "Archived invoices stay here for thirty days and then they are removed for good",
        balanced: Boolean = true,
        fill: Boolean = true,
        alignment: Alignment.Horizontal = Alignment.Start,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ): Laid {
        lateinit var text: TextLayoutResult
        var outer = Rect.Zero
        var inner = Rect.Zero
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    ArecaThemeProvider {
                        Box(Modifier.width(300.dp)) {
                            Text(
                                text = sentence,
                                variant = TextVariant.BodyMedium,
                                modifier = Modifier
                                    .onPlaced { outer = it.boundsInParent() }
                                    .then(if (fill) Modifier.fillMaxWidth() else Modifier)
                                    .then(if (balanced) Modifier.balancedText(alignment) else Modifier)
                                    .onPlaced { inner = it.boundsInParent() },
                                onTextLayout = { text = it },
                            )
                        }
                    }
                }
            }
            waitForIdle()
        }
        return Laid(text, inner.translate(-outer.left, -outer.top), outer.width.toInt())
    }
}
