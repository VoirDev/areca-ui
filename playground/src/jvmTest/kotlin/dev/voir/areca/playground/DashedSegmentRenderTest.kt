package dev.voir.areca.playground

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import dev.voir.areca.charts.ColumnChart
import dev.voir.areca.charts.ColumnChartBar
import dev.voir.areca.charts.ColumnChartColumn
import dev.voir.areca.charts.ColumnChartLayout
import dev.voir.areca.charts.ColumnChartSegment
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap

/** Renders a bar with a dashed part and reads its pixels: only the solid part is filled. */
@OptIn(ExperimentalComposeUiApi::class)
class DashedSegmentRenderTest {

    @Test
    fun `a dashed segment is an outline above the solid one`() {
        val solid = strongPixels(dashed = false)
        val outlined = strongPixels(dashed = true)

        // Both parts are the same height, so an outline leaves a little over half of the ink.
        assertTrue(outlined > solid / 2, "the solid part and an outline are drawn: $outlined of $solid")
        assertTrue(outlined < solid * 3 / 4, "the dashed part is not filled: $outlined of $solid")
    }

    @Test
    fun `an outline stays inside the bar`() {
        assertEquals(inkWidth(dashed = false), inkWidth(dashed = true))
    }

    private fun strongPixels(dashed: Boolean): Int = inked(dashed).size

    private fun inkWidth(dashed: Boolean): Int = inked(dashed).map { it.first }.distinct().size

    /** The pixels drawn in the bar's full red. */
    private fun inked(dashed: Boolean): List<Pair<Int, Int>> {
        val scene = ImageComposeScene(width = Size, height = Size, density = Density(2f)) {
            ArecaThemeProvider {
                ColumnChart(
                    columns = listOf(
                        ColumnChartColumn(
                            key = 0,
                            bars = listOf(
                                ColumnChartBar(
                                    listOf(ColumnChartSegment(50f, Color.Red), ColumnChartSegment(50f, Color.Red, dashed = dashed)),
                                ),
                            ),
                            label = "",
                        ),
                    ),
                    layout = ColumnChartLayout.Fill,
                )
            }
        }
        val image = try {
            scene.render()
        } finally {
            scene.close()
        }
        val bitmap = Bitmap.makeFromImage(image)
        return (0 until Size).flatMap { x -> (0 until Size).map { y -> x to y } }.filter { (x, y) ->
            val argb = bitmap.getColor(x, y)
            (argb ushr 24) > 0xC0 && (argb shr 16 and 0xFF) > 0xC0 && (argb and 0xFFFF) == 0
        }
    }

    private companion object {
        const val Size = 400
    }
}
