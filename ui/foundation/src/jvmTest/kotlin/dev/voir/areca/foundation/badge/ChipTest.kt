package dev.voir.areca.foundation.badge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.voir.areca.theme.ArecaSizing
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How much room a [Chip] takes in layout, and what its remove cross does. */
@OptIn(ExperimentalTestApi::class, ExperimentalLayoutApi::class)
class ChipTest {

    @Test
    fun `a pressable chip reserves the touch target by default`() = runComposeUiTest {
        setContent {
            ArecaThemeProvider(sizing = ArecaSizing.touch()) {
                Box(Modifier.testTag("slot")) {
                    Chip("Food", onSelectedChange = {})
                }
            }
        }
        assertEquals(48.dp, onNodeWithTag("slot").getBoundsInRoot().let { it.bottom - it.top })
    }

    @Test
    fun `chips that reserve nothing wrap with the same gap down as across`() = runComposeUiTest {
        setContent {
            ArecaThemeProvider(sizing = ArecaSizing.touch()) {
                val size = ChipSize.default(touchTarget = 0.dp)
                FlowRow(
                    Modifier.width(200.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Chip("Eight GB", Modifier.testTag("a"), onSelectedChange = {}, size = size)
                    Chip("Sixteen GB", Modifier.testTag("b"), onSelectedChange = {}, size = size)
                    Chip("Thirty-two GB", Modifier.testTag("c"), onSelectedChange = {}, size = size)
                }
            }
        }
        val a = onNodeWithTag("a").getBoundsInRoot()
        val b = onNodeWithTag("b").getBoundsInRoot()
        val c = onNodeWithTag("c").getBoundsInRoot()
        assertEquals(a.top, b.top, "the first two chips share a line")
        assertTrue(c.top > a.top, "the third chip wraps")
        assertEquals(b.left - a.right, c.top - a.bottom, "gap across vs gap down")
        assertTrue(a.bottom - a.top < 48.dp, "a chip that reserves nothing is its drawn height")
    }

    @Test
    fun `the remove cross does not grow the chip`() = runComposeUiTest {
        setContent {
            ArecaThemeProvider(sizing = ArecaSizing.touch()) {
                val size = ChipSize.default(touchTarget = 0.dp)
                Box {
                    Chip("Food", Modifier.testTag("plain"), onSelectedChange = {}, size = size)
                }
                Box {
                    Chip("Food", Modifier.testTag("removable"), onSelectedChange = {}, onRemove = {}, size = size)
                }
            }
        }
        assertEquals(
            onNodeWithTag("plain").getBoundsInRoot().let { it.bottom - it.top },
            onNodeWithTag("removable").getBoundsInRoot().let { it.bottom - it.top },
        )
    }

    @Test
    fun `the cross removes a chip that also toggles`() = runComposeUiTest {
        var removed = false
        var toggled = false
        setContent {
            ArecaThemeProvider(sizing = ArecaSizing.touch()) {
                Chip(
                    "Food",
                    onSelectedChange = { toggled = true },
                    onRemove = { removed = true },
                    removeContentDescription = "Remove Food",
                )
            }
        }
        onNodeWithContentDescription("Remove Food").performClick()
        assertTrue(removed)
        assertTrue(!toggled)
    }
}
