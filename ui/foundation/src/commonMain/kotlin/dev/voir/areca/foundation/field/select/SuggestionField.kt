package dev.voir.areca.foundation.field.select

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.roundToIntRect
import dev.voir.areca.foundation.button.IconButton
import dev.voir.areca.foundation.field.FieldDefaults
import dev.voir.areca.foundation.field.FieldScope
import dev.voir.areca.foundation.field.FieldSize
import dev.voir.areca.foundation.field.FieldStatus
import dev.voir.areca.foundation.field.FieldStyle
import dev.voir.areca.foundation.field.TextField
import dev.voir.areca.foundation.icon.Icon
import dev.voir.areca.foundation.list.ListItemSize
import dev.voir.areca.foundation.list.LocalListItemSize
import dev.voir.areca.foundation.overlay.DropdownPopupStyle
import dev.voir.areca.foundation.overlay.LocalDropdownPopupStyle
import dev.voir.areca.icon.BundledIcons
import dev.voir.areca.icon.Cross
import dev.voir.areca.theme.ArecaTheme

/**
 * A [TextField] with suggestions in a panel floating under it: the user's earlier values, popular
 * ones, a catalogue's matches. It takes the typed text as it is when none fits.
 *
 * Use it for a free-text value that is usually one of a known set: a brand, a model, a store. Use
 * [SelectField] or [SelectFlowModal] when the value must be one of the options.
 *
 * **Flow.** The panel opens when the field takes focus, so recent or popular values can show before
 * anything is typed, and stays open while typing. It closes on a pick, on the keyboard's action, on
 * Escape, on a press outside it and when the field loses focus; after a pick it stays closed until the
 * text is edited again or the field is pressed. It floats over the page, so nothing under it moves,
 * and it keeps its height while it is open — it grows to fit more rows but never shrinks as the
 * matches narrow. Opening waits for the keyboard to settle and scrolls the field's container so the
 * field and a full panel are in view; then the panel picks its side once for that opening: under the
 * field, or above it when under is too short and above is roomier. Above, it keeps the height it
 * opened at, so its top edge never moves. It is at most [maxVisibleRows] rows tall and stops short of
 * the keyboard and of a [dev.voir.areca.foundation.layout.BaseLayout]'s bars; the rows scroll past
 * that. The panel fades and grows in from the corner that touches the field and shrinks back into it, keeping
 * what it showed while it leaves; rows fade as they come and go and slide to their new places. With
 * the theme's reduced motion, everything snaps.
 *
 * **States.** Each non-empty section is listed under its title, each option drawn by [row] — by
 * default its label with the typed part in bold and a tick on the option that equals the text. While [loading], the current rows stay and a
 * thin line runs along the panel's top; with no rows yet, placeholders stand in. With nothing to
 * offer for typed text, the panel says [SuggestionFieldLabels.noMatches]. With [onUseTyped], a row
 * pinned to the bottom offers the typed text as it is while no option carries it.
 *
 * **Controlled.** The text, the sections and [loading] are the caller's: match and fetch in your own
 * state, debounced as your source needs, and pass the sections that fit [value] on every change. Keep
 * the option instances while they are unchanged — a row whose option, and the typed text, stay the
 * same is not recomposed.
 *
 * The keyboard's action takes the option whose label equals the text, otherwise the typed text
 * through [onUseTyped], then runs the action's default (Done hides the keyboard, Next moves on).
 *
 * @param Value Type of the values the options carry.
 * @param value The text in the field.
 * @param onValueChange Called with the new text on every edit.
 * @param sections The options that fit [value], in titled groups: "Recent", "Popular". A section with
 *   no options is not drawn.
 * @param onSuggestionSelect Called when an option is picked. Set the field's text from it.
 * @param modifier Modifier applied to the field.
 * @param loading Whether newer suggestions are being fetched.
 * @param onUseTyped Called with the trimmed typed text when it is taken as it is, from the pinned
 *   "Use “…”" row or the keyboard's action. Null for no such row.
 * @param labels The words of the field and its panel.
 * @param style Color palette and container shape of the field.
 * @param size Typography, paddings and vertical metrics of the field.
 * @param panelStyle Surface of the panel: the dropdown look of the theme.
 * @param maxVisibleRows How many one-line rows tall the panel grows before its rows scroll; titles
 *   and two-line rows take some of that room.
 * @param field Scope from an enclosing [dev.voir.areca.foundation.field.FieldGroup].
 * @param status Semantic state. Comes from [field] unless given.
 * @param enabled When false, the field is disabled and the panel stays closed.
 * @param placeholder Shown while the field is empty.
 * @param leading Optional leading slot of the field.
 * @param keyboardOptions Software keyboard options; its `imeAction` is the action described above.
 * @param interactionSource Source of the field's interactions; one is created when null.
 * @param row Draws one option. Which options there are is [sections]; what a row shows is this slot.
 *   [SuggestionFieldDefaults.Row] by default — the label with the typed part in bold, the
 *   description, the detail and a tick on the equal option. A custom row calls `onPick(option)` when
 *   pressed and can reuse [SuggestionFieldDefaults.highlighted].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
public fun <Value> SuggestionField(
    value: String,
    onValueChange: (String) -> Unit,
    sections: List<SelectOptionSection<Value>>,
    onSuggestionSelect: (SelectOption<Value>) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    onUseTyped: ((String) -> Unit)? = null,
    labels: SuggestionFieldLabels = LocalSuggestionFieldLabels.current ?: SuggestionFieldLabels.English,
    style: FieldStyle = FieldDefaults.style,
    size: FieldSize = FieldDefaults.size,
    panelStyle: DropdownPopupStyle = LocalDropdownPopupStyle.current ?: DropdownPopupStyle.Default,
    maxVisibleRows: Int = DefaultMaxVisibleRows,
    field: FieldScope? = null,
    status: FieldStatus = field?.status ?: FieldStatus.Default,
    enabled: Boolean = field?.enabled ?: true,
    placeholder: (@Composable RowScope.() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    interactionSource: MutableInteractionSource? = null,
    row: SuggestionRow<Value> = { option, typed, onPick -> SuggestionFieldDefaults.Row(option, typed, onPick) },
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    // From the focus system rather than the interaction source: a field focused in the frame it first
    // appears emits its focus before a collector of the source has started.
    var focused by remember { mutableStateOf(false) }
    // Closed by a pick, the keyboard's action, Escape or a press outside, until the next edit or press.
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(focused) { if (!focused) dismissed = false }
    LaunchedEffect(source) {
        // On release rather than press: a press outside closes the panel first, so the field's own
        // press would otherwise reopen it before the outside press is handled.
        source.interactions.collect { if (it is PressInteraction.Release) dismissed = false }
    }

    val typed = value.trim()
    val hasOptions = sections.any { it.options.isNotEmpty() }
    val carried = typed.isNotEmpty() && sections.any { section -> section.options.any { it.label.equals(typed, ignoreCase = true) } }
    val offerTyped = onUseTyped != null && typed.isNotEmpty() && !carried
    val open = enabled && focused && !dismissed && (hasOptions || loading || typed.isNotEmpty())

    // Stable callbacks for the rows, so a recomposition here does not recompose them.
    val currentSelect by rememberUpdatedState(onSuggestionSelect)
    val currentUseTyped by rememberUpdatedState(onUseTyped)
    val currentTyped by rememberUpdatedState(typed)
    val pick = remember {
        { option: SelectOption<Value> ->
            dismissed = true
            currentSelect(option)
        }
    }
    val useTyped = remember {
        {
            dismissed = true
            currentUseTyped?.invoke(currentTyped)
            Unit
        }
    }

    val density = LocalDensity.current
    // Menu rows: the list's own horizontal inset, a touch target's height and no more, so the panel
    // shows its rows densely rather than at a settings list's spacing.
    val layoutDirection = LocalLayoutDirection.current
    val baseRow = LocalListItemSize.current ?: ListItemSize.Default
    val rowSize = baseRow.copy(
        contentPadding = PaddingValues(
            start = baseRow.contentPadding.calculateStartPadding(layoutDirection),
            end = baseRow.contentPadding.calculateEndPadding(layoutDirection),
            top = ArecaTheme.spacing.xs,
            bottom = ArecaTheme.spacing.xs,
        ),
    )
    val titleLine = rowSize.titleTextStyle.lineHeight.takeIf { it.isSp } ?: (rowSize.titleTextStyle.fontSize * 1.2f)
    val rowHeight = maxOf(rowSize.minHeight, with(density) { titleLine.toDp() } + ArecaTheme.spacing.xs * 2)
    val listPadding = ArecaTheme.spacing.xs
    val maxHeightPx = with(density) { (rowHeight * maxVisibleRows + listPadding * 2).roundToPx() }
    val rowHeightPx = with(density) { rowHeight.roundToPx() }
    val gapPx = with(density) { ArecaTheme.spacing.xs.toPx() }
    // Room kept above the field when it scrolls into view, so a label over it stays visible, and
    // under the panel, so a bar or the keyboard below does not touch it.
    val labelRoomPx = with(density) { ArecaTheme.spacing.xl4.toPx() }
    val clearancePx = with(density) { ArecaTheme.spacing.xl3.toPx() }

    val anchor = remember { SuggestionAnchor() }
    val relocation = remember { BringIntoViewRequester() }
    val keyboard = WindowInsets.ime
    // Whether this opening has found its place: the panel shows only once the keyboard has stopped
    // moving and the page has scrolled the field and a full panel into view, so it opens once, on
    // the side it keeps, instead of opening under the field and hopping above as the keyboard rises.
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        placed = false
        if (!open) return@LaunchedEffect
        snapshotFlow { keyboard.getBottom(density) }.collectLatest {
            // Two frames at the same keyboard height: it has stopped, and the layout after its last
            // step has run.
            withFrameNanos {}
            withFrameNanos {}
            anchor.bounds?.let { bounds ->
                relocation.bringIntoView(
                    Rect(0f, -labelRoomPx, bounds.width.toFloat(), bounds.height + gapPx + maxHeightPx + clearancePx),
                )
            }
            placed = true
        }
    }

    val focusRequester = remember { FocusRequester() }
    Box(
        modifier = modifier
            .bringIntoViewRequester(relocation)
            .onGloballyPositioned { anchor.bounds = it.boundsInWindow().roundToIntRect() },
    ) {
        TextField(
            value = value,
            onValueChange = {
                dismissed = false
                onValueChange(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.hasFocus }
                .onPreviewKeyEvent { event ->
                    if (open && event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        dismissed = true
                        true
                    } else {
                        false
                    }
                }
                .semantics {
                    if (enabled) {
                        stateDescription = if (open) labels.expanded else labels.collapsed
                        if (open) {
                            collapse {
                                dismissed = true
                                true
                            }
                        } else {
                            expand {
                                dismissed = false
                                focusRequester.requestFocus()
                                true
                            }
                        }
                    }
                },
            style = style,
            size = size,
            field = field,
            status = status,
            enabled = enabled,
            leading = leading,
            trailing = if (enabled && value.isNotEmpty()) {
                {
                    IconButton(
                        onClick = {
                            dismissed = false
                            onValueChange("")
                            focusRequester.requestFocus()
                        },
                        // Focus belongs to the field, as in SearchField.
                        modifier = Modifier.focusProperties { canFocus = false },
                    ) {
                        Icon(imageVector = BundledIcons.Cross, contentDescription = labels.clear)
                    }
                }
            } else {
                null
            },
            placeholder = placeholder,
            keyboardOptions = keyboardOptions,
            keyboardActions = KeyboardActions(
                onAny = {
                    val exact = if (typed.isEmpty()) {
                        null
                    } else {
                        sections.firstNotNullOfOrNull { section ->
                            section.options.firstOrNull { it.enabled && it.label.equals(typed, ignoreCase = true) }
                        }
                    }
                    when {
                        exact != null -> pick(exact)
                        onUseTyped != null && typed.isNotEmpty() -> useTyped()
                        else -> dismissed = true
                    }
                    defaultKeyboardAction(keyboardOptions.imeAction)
                },
            ),
            singleLine = true,
            interactionSource = source,
        )
        SuggestionPanel(
            visible = open && placed,
            anchor = anchor,
            sections = sections,
            typed = typed,
            loading = loading,
            offerTyped = offerTyped,
            labels = labels,
            panelStyle = panelStyle,
            maxVisibleRows = maxVisibleRows,
            listPaddingPx = with(density) { listPadding.roundToPx() },
            rowHeightPx = rowHeightPx,
            rowSize = rowSize,
            onPick = pick,
            onUseTyped = useTyped,
            onDismiss = { dismissed = true },
            row = row,
        )
    }
}

/** How many rows a [SuggestionField]'s panel shows before they scroll, unless told otherwise. */
private const val DefaultMaxVisibleRows = 5
