package dev.voir.areca.foundation.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a bar's hint is broken into its two lines. */
@OptIn(ExperimentalTestApi::class)
class BottomActionBarHintTest {
    @Test
    fun `a hint that fits on two lines is balanced and shown whole`() {
        val plain = hint(TwoLines, balanced = false)
        val balanced = hint(TwoLines, balanced = true)

        assertEquals(2, balanced.lineCount)
        assertEquals(plain.size.height, balanced.size.height)
        assertTrue(balanced.size.width < plain.size.width)
        assertEquals(TwoLines.length, balanced.getLineEnd(1, visibleEnd = true))
    }

    @Test
    fun `a hint too long for two lines keeps the full width`() {
        val plain = hint(TooLong, balanced = false)
        val balanced = hint(TooLong, balanced = true)

        assertTrue(plain.multiParagraph.didExceedMaxLines)
        assertTrue(balanced.multiParagraph.didExceedMaxLines)
        assertEquals(plain.size, balanced.size)
        assertEquals(plain.getLineEnd(1, visibleEnd = true), balanced.getLineEnd(1, visibleEnd = true))
    }

    private fun hint(text: String, balanced: Boolean): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        runComposeUiTest {
            setContent {
                ArecaThemeProvider {
                    Box(Modifier.width(320.dp)) {
                        BottomActionBar(
                            actionText = "Save",
                            onAction = {},
                            enabled = false,
                            hint = text,
                            size = BottomActionBarSize.default(balanced = balanced),
                        )
                    }
                }
            }
            onNodeWithText(text).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        }
        return results.single()
    }

    private companion object {
        const val TwoLines = "Add a name and choose a workspace to save this project"
        const val TooLong = "Add a name, choose a workspace, invite at least one teammate, pick a colour and " +
            "accept the terms of the plan before you can save this project for the first time"
    }
}
