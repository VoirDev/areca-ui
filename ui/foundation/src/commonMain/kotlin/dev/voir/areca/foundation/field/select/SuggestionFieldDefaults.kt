package dev.voir.areca.foundation.field.select

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import dev.voir.areca.foundation.list.CheckmarkListItem
import dev.voir.areca.foundation.text.Text

/**
 * How a [SuggestionField] draws one option: called with the option, the trimmed typed text and the
 * callback that picks an option. Call `onPick(option)` when the row is pressed.
 *
 * The panel keys, animates and sizes the rows; the slot draws only the row itself. A row whose
 * option and typed text are unchanged is not recomposed, as long as the slot is a stable lambda —
 * one that captures nothing, or a remembered one.
 *
 * @param Value Type of the values the options carry.
 */
public typealias SuggestionRow<Value> =
    @Composable (option: SelectOption<Value>, typed: String, onPick: (SelectOption<Value>) -> Unit) -> Unit

/** The stock parts of a [SuggestionField], for a `row` slot that keeps some of them. */
public object SuggestionFieldDefaults {
    /**
     * The stock row: the option's mark, its label with the typed part in bold, its description and
     * detail, and a tick when its label equals the typed text. A disabled option is listed but cannot
     * be picked.
     *
     * @param Value Type of the values the options carry.
     * @param option The option the row draws.
     * @param typed The trimmed typed text.
     * @param onPick Called with [option] when the row is pressed.
     * @param modifier Modifier applied to the row.
     */
    @Composable
    public fun <Value> Row(
        option: SelectOption<Value>,
        typed: String,
        onPick: (SelectOption<Value>) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val title = remember(option.label, typed) { highlighted(option.label, typed) }
        val leading = option.leading
        CheckmarkListItem(
            modifier = modifier,
            selected = typed.isNotEmpty() && option.label.equals(typed, ignoreCase = true),
            onClick = { onPick(option) },
            title = { Text(title) },
            subtitle = option.description?.let { line -> { Text(line) } },
            value = option.detail?.let { detail -> { Text(detail) } },
            enabled = option.enabled,
            leading = leading?.let { mark -> { mark() } },
        )
    }

    /**
     * [label] with the first occurrence of [typed] in semibold, ignoring case — the stock row's title.
     *
     * @param label The text to draw.
     * @param typed The trimmed typed text; empty for no emphasis.
     * @return The label, ready for a `Text`.
     */
    public fun highlighted(label: String, typed: String): AnnotatedString {
        val at = if (typed.isEmpty()) -1 else label.indexOf(typed, ignoreCase = true)
        if (at < 0) return AnnotatedString(label)
        return buildAnnotatedString {
            append(label, 0, at)
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(label, at, at + typed.length) }
            append(label, at + typed.length, label.length)
        }
    }
}
