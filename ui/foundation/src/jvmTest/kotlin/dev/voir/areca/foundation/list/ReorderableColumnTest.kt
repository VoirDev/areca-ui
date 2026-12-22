package dev.voir.areca.foundation.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Rows of a [ReorderableColumn] move by their handle: dragged, with the keyboard, or by a screen reader. */
@OptIn(ExperimentalTestApi::class)
class ReorderableColumnTest {

    private val moves = mutableListOf<Pair<Int, Int>>()
    private var order = listOf("Top", "Middle", "Bottom")

    private fun androidx.compose.ui.test.ComposeUiTest.showList() {
        setContent {
            var rows by remember { mutableStateOf(order) }
            ArecaThemeProvider {
                Box(Modifier.width(320.dp).testTag("list")) {
                    ReorderableColumn(
                        items = rows,
                        key = { it },
                        onMove = { from, to ->
                            moves += from to to
                            rows = rows.toMutableList().apply { add(to, removeAt(from)) }
                            order = rows
                        },
                    ) { row ->
                        ListItem(title = { Text(row) }, dragging = dragging, trailing = { ReorderHandle() })
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun androidx.compose.ui.test.ComposeUiTest.handle(index: Int): SemanticsNodeInteraction =
        onAllNodesWithContentDescription(ReorderableColumnLabels.English.handle, useUnmergedTree = true)[index]

    @Test
    fun `dragging a row past two others puts it last`() = runComposeUiTest {
        showList()
        val rowHeight = onNodeWithText("Middle").getBoundsInRoot().let { it.bottom - it.top }

        handle(0).performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, viewConfiguration.touchSlop + 1f))
            repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(0f, rowHeight.toPx() * 0.25f)) }
            up()
        }
        waitForIdle()

        assertEquals(listOf(0 to 2), moves)
        assertEquals(listOf("Middle", "Bottom", "Top"), order)
        val top = onNodeWithText("Top").getBoundsInRoot().top
        val bottom = onNodeWithText("Bottom").getBoundsInRoot().top
        assertTrue(top > bottom, "the dropped row is drawn last")
    }

    @Test
    fun `a short drag puts the row back where it was`() = runComposeUiTest {
        showList()
        handle(1).performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, viewConfiguration.touchSlop + 4f))
            up()
        }
        waitForIdle()
        assertEquals(emptyList(), moves)
    }

    @Test
    fun `a focused handle moves its row with the arrow keys`() = runComposeUiTest {
        showList()
        handle(2).requestFocus()
        handle(2).performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        assertEquals(listOf(2 to 1), moves)
        assertEquals(listOf("Top", "Bottom", "Middle"), order)
    }

    @Test
    fun `a screen reader moves a row with the handle's actions and the ends offer one direction`() = runComposeUiTest {
        showList()
        val first = handle(0).fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }
        assertEquals(listOf(ReorderableColumnLabels.English.moveDown), first)

        val middle = handle(1).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Move up", "Move down"), middle.map { it.label })
        middle.first { it.label == "Move down" }.action()
        waitForIdle()
        assertEquals(listOf(1 to 2), moves)
        assertEquals(listOf("Top", "Bottom", "Middle"), order)
    }
}
