package dev.voir.areca.modifier

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth

/**
 * Wraps a short text into lines of about the same length, so its last line is not a lone word.
 *
 * The text is laid out in the narrowest width that takes no more height than the full one, so it
 * never grows taller; a text that fits on one line is left as it is. Compose's own
 * `LineBreak.Heading` does this on Android only: the other platforms accept it and ignore it.
 *
 * For sentences of two to four lines — a title, a hint, an empty state. A long paragraph reads
 * better filling its width, and each balanced text is measured several times.
 *
 * Put it last in the text's modifier, after its width and padding, and give it the [alignment] that
 * matches the text's `textAlign`. Never use it with `maxLines`: a text cut short keeps its height
 * however narrow it gets, so it would be narrowed to its longest word.
 *
 * ```kotlin
 * Text(
 *     text = "Invoices you archive stay here for thirty days.",
 *     modifier = Modifier.fillMaxWidth().balancedText(Alignment.CenterHorizontally),
 *     textAlign = TextAlign.Center,
 * )
 * ```
 *
 * @param alignment Where the narrowed text stands when its width is fixed from outside, by
 *   `fillMaxWidth` or a weight. Follows the layout direction.
 * @return The receiver, with the balancing appended.
 */
public fun Modifier.balancedText(alignment: Alignment.Horizontal = Alignment.Start): Modifier =
    balancedLayout(alignment) { fullWidth ->
        balancedWidth(
            longestWord = minIntrinsicWidth(Constraints.Infinity),
            fullWidth = fullWidth,
            heightAt = ::minIntrinsicHeight,
        )
    }

/**
 * [balancedText] for a text drawn with `maxLines`, which a component of ours cuts short.
 *
 * Lines are counted on a measurement of [text] without the limit, because the drawn text never
 * reports more than [maxLines] and would be narrowed until it lost its end. A text that does not
 * fit in [maxLines] keeps the full width, to show as much of itself as it can.
 *
 * @param text The text as drawn.
 * @param style The style it is drawn in.
 * @param maxLines The limit it is drawn with.
 * @param alignment Where the narrowed text stands in a width fixed from outside.
 * @return The receiver, with the balancing appended.
 */
@Composable
internal fun Modifier.balancedText(
    text: String,
    style: TextStyle,
    maxLines: Int,
    alignment: Alignment.Horizontal,
): Modifier {
    val measurer = rememberTextMeasurer()
    return balancedLayout(alignment) { fullWidth ->
        val linesAt = { width: Int ->
            measurer.measure(text, style, constraints = Constraints(maxWidth = width)).lineCount
        }
        if (linesAt(fullWidth) > maxLines) {
            fullWidth
        } else {
            balancedWidth(
                longestWord = minIntrinsicWidth(Constraints.Infinity),
                fullWidth = fullWidth,
                heightAt = linesAt,
            )
        }
    }
}

/**
 * Lays a text that wraps out in the width [widthFor] picks, and one that does not as it is.
 *
 * @param alignment Where the narrowed text stands in a width fixed from outside.
 * @param widthFor The width to give the text, from the full width there is.
 */
private fun Modifier.balancedLayout(
    alignment: Alignment.Horizontal,
    widthFor: IntrinsicMeasurable.(fullWidth: Int) -> Int,
): Modifier = layout { measurable, constraints ->
    val wraps = constraints.hasBoundedWidth &&
        measurable.maxIntrinsicWidth(Constraints.Infinity) > constraints.maxWidth
    if (!wraps) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    val balanced = measurable.widthFor(constraints.maxWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = balanced, maxWidth = balanced))
    val width = constraints.constrainWidth(placeable.width)
    layout(width, constraints.constrainHeight(placeable.height)) {
        placeable.place(alignment.align(placeable.width, width, layoutDirection), 0)
    }
}

/**
 * The narrowest width, in pixels, at which a text is no taller than at [fullWidth].
 *
 * @param longestWord Width of the longest word, the least the text is narrowed to: below it the
 *   word itself would be broken.
 * @param fullWidth Width there is.
 * @param heightAt Height of the text at a width, in any unit. Never grows as the width does.
 * @return A width from [longestWord] to [fullWidth], or [fullWidth] when the longest word does not
 *   fit.
 */
internal fun balancedWidth(longestWord: Int, fullWidth: Int, heightAt: (width: Int) -> Int): Int {
    if (longestWord >= fullWidth) return fullWidth
    val fullHeight = heightAt(fullWidth)
    var low = longestWord
    var high = fullWidth
    while (low < high) {
        val middle = (low + high) / 2
        if (heightAt(middle) <= fullHeight) high = middle else low = middle + 1
    }
    return high
}
