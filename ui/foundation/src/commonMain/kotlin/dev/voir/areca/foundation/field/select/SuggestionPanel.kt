package dev.voir.areca.foundation.field.select

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import dev.voir.areca.theme.slide
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.voir.areca.foundation.feedback.ProgressBar
import dev.voir.areca.foundation.feedback.ProgressBarSize
import dev.voir.areca.foundation.feedback.SkeletonGroup
import dev.voir.areca.foundation.list.ListItem
import dev.voir.areca.foundation.list.ListItemSize
import dev.voir.areca.foundation.list.ListItemSkeleton
import dev.voir.areca.foundation.list.LocalListItemSize
import dev.voir.areca.foundation.layout.BaseLayoutBars
import dev.voir.areca.foundation.layout.LocalBaseLayoutBars
import dev.voir.areca.foundation.overlay.AnchoredPlacement
import dev.voir.areca.foundation.overlay.DropdownPopupSize
import dev.voir.areca.foundation.overlay.DropdownPopupStyle
import dev.voir.areca.foundation.overlay.horizontalPositionFor
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.theme.ArecaTheme
import dev.voir.areca.theme.tween
import kotlin.math.max
import kotlin.math.min

/**
 * Where a [SuggestionField] sits in the window, written as it is placed and read only while the panel
 * is laid out, so a field that moves relayouts the panel without recomposing anything.
 */
internal class SuggestionAnchor {
    /** The field's rectangle in window coordinates, or `null` before it has been placed. */
    var bounds: IntRect? by mutableStateOf(null)
}

/**
 * What one opening of the panel keeps between layout passes. Plain fields, written and read during
 * layout and positioning only: nothing recomposes when they change.
 */
internal class SuggestionPanelSession {
    /** The tallest the panel's rows have wanted to be since it opened, in pixels. */
    var steadyHeight: Int = 0

    /** Whether the panel sits above the field rather than under it. */
    var above: Boolean = false

    private var decided = false

    /** Forgets the side and the height, for a new opening. */
    fun reset() {
        steadyHeight = 0
        above = false
        decided = false
    }

    /**
     * Picks the side for this opening, once: under the field unless the room there is short of
     * [needed] and above is roomier. The panel opens only after the keyboard has settled and the page
     * has scrolled to make room, so the rooms it is picked from are the final ones; it never flips
     * while open.
     */
    fun decideSide(below: Int, above: Int, needed: Int) {
        if (decided) return
        this.above = below < needed && above > below
        decided = true
    }
}

/**
 * Puts the panel under or above the field, as [session] decided while measuring it, its leading edge
 * on the field's.
 */
internal class SuggestionPanelPosition(
    private val session: SuggestionPanelSession,
    private val gap: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = horizontalPositionFor(
            placement = AnchoredPlacement.BelowStart,
            anchor = anchorBounds,
            popupWidth = popupContentSize.width,
            offsetX = 0,
            layoutDirection = layoutDirection,
        )
        val y = if (session.above) {
            anchorBounds.top - gap - popupContentSize.height
        } else {
            anchorBounds.bottom + gap
        }
        return IntOffset(x, y)
    }
}

/**
 * The floating panel of a [SuggestionField]: a lazy list of the sections, a pinned row that takes the
 * typed text, a loading line along its top, and the panel's size rules (see [panelMeasure]).
 */
@Composable
internal fun <Value> SuggestionPanel(
    visible: Boolean,
    anchor: SuggestionAnchor,
    sections: List<SelectOptionSection<Value>>,
    typed: String,
    loading: Boolean,
    offerTyped: Boolean,
    labels: SuggestionFieldLabels,
    panelStyle: DropdownPopupStyle,
    maxVisibleRows: Int,
    listPaddingPx: Int,
    rowHeightPx: Int,
    rowSize: ListItemSize,
    onPick: (SelectOption<Value>) -> Unit,
    onUseTyped: () -> Unit,
    onDismiss: () -> Unit,
    row: SuggestionRow<Value>,
) {
    val motion = ArecaTheme.motion
    // Follows `visible`; its currentState stays true until the exit has run, which keeps the panel
    // composed while it leaves.
    val visibility = remember { MutableTransitionState(false) }
    val session = remember { SuggestionPanelSession() }
    val rowHeight = remember { MeasuredRowHeight() }
    // A fresh opening, not one caught while leaving: start from the field's side and height again.
    if (visible && !visibility.currentState && visibility.isIdle) session.reset()
    visibility.targetState = visible
    val leaving = !motion.reduceMotion && (visibility.currentState || !visibility.isIdle)
    if (!visible && !leaving) return

    // While it leaves, the panel keeps what it showed: a pick changes the sections under a fading panel.
    val shown = remember { ShownContent<Value>() }
    if (visible || shown.sections == null) shown.update(sections, typed, loading, offerTyped)
    val shownSections = shown.sections.orEmpty()
    val shownTyped = shown.typed
    val shownLoading = shown.loading
    val shownOfferTyped = shown.offerTyped

    val density = LocalDensity.current
    val gap = with(density) { ArecaTheme.spacing.xs.roundToPx() }
    val margin = with(density) { ArecaTheme.spacing.md.roundToPx() }
    val position = remember(gap) { SuggestionPanelPosition(session, gap) }
    // Taken here, outside the popup: inside it a platform popup window reports its own size and insets.
    val window = LocalWindowInfo.current
    val bars = LocalBaseLayoutBars.current
    val keyboard = WindowInsets.ime
    val safe = WindowInsets.safeDrawing
    val panelSize = DropdownPopupSize.Default
    val hasOptions = shownSections.any { it.options.isNotEmpty() }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, clippingEnabled = false),
    ) {
        val rooms = PanelRooms(anchor, window, bars, keyboard, safe, density, gap, margin)
        val transition = rememberTransition(visibility, label = "SuggestionPanel")
        // 0 hidden, 1 shown: the fade follows it directly and the scale from HiddenScale up to 1.
        val appearance by transition.animateFloat(
            transitionSpec = {
                when {
                    motion.reduceMotion -> snap()
                    targetState -> motion.fast.tween(motion.enter)
                    else -> motion.fast.tween(motion.exit)
                }
            },
            label = "appearance",
        ) { open -> if (open) 1f else 0f }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        // A press on a row while the panel leaves must not pick it a second time.
        val inputWhileLeaving = if (visible) {
            Modifier
        } else {
            Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }
        CompositionLocalProvider(LocalListItemSize provides rowSize) {
            Layout(
                contents = listOf(
                    {
                        SuggestionList(
                            rowHeight = rowHeight,
                            sections = shownSections,
                            typed = shownTyped,
                            loading = shownLoading,
                            labels = labels,
                            onPick = onPick,
                            row = row,
                        )
                    },
                    {
                        if (shownOfferTyped) {
                            SelectFlowModalDefaults.CreateOptionRow(text = labels.useTyped(shownTyped), onClick = onUseTyped)
                        }
                    },
                    {
                        if (shownLoading && hasOptions) {
                            ProgressBar(
                                progress = null,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                contentDescription = labels.loading,
                                size = ProgressBarSize.default(thickness = LoadingLineThickness),
                            )
                        }
                    },
                ),
                modifier = Modifier
                    .graphicsLayer {
                        alpha = appearance
                        scaleX = HiddenScale + (1f - HiddenScale) * appearance
                        scaleY = scaleX
                        // Grows from the corner that touches the field; the side is known once laid out.
                        transformOrigin = TransformOrigin(if (rtl) 1f else 0f, if (session.above) 1f else 0f)
                    }
                    .then(inputWhileLeaving)
                    .animateContentSize(ArecaTheme.motion.fast.tween(ArecaTheme.motion.enter))
                    .shadow(panelStyle.shadowElevation, panelStyle.shape, clip = false)
                    .clip(panelStyle.shape)
                    .background(panelStyle.bg)
                    .border(panelSize.borderWidth, panelStyle.border, panelStyle.shape),
                measurePolicy = { (list, use, line), _ ->
                    // The rows' real height once one is laid out, the estimate before.
                    val row = rowHeight.px.takeIf { it > 0 } ?: rowHeightPx
                    panelMeasure(list, use, line, rooms, session, row * maxVisibleRows + listPaddingPx * 2, row)
                },
            )
        }
    }
}

/**
 * The height of the panel's shortest row as laid out, in pixels — a one-line row — or 0 before any.
 * Written while rows are measured and read while the panel is, so learning it costs a relayout of the
 * panel and no recomposition.
 */
internal class MeasuredRowHeight {
    var px: Int by mutableIntStateOf(0)
        private set

    fun note(height: Int) {
        if (height > 0 && (px == 0 || height < px)) px = height
    }
}

/** What the panel draws; kept as it was while the panel leaves. Plain fields, read where they are written. */
private class ShownContent<Value> {
    var sections: List<SelectOptionSection<Value>>? = null
    var typed: String = ""
    var loading: Boolean = false
    var offerTyped: Boolean = false

    fun update(sections: List<SelectOptionSection<Value>>, typed: String, loading: Boolean, offerTyped: Boolean) {
        this.sections = sections
        this.typed = typed
        this.loading = loading
        this.offerTyped = offerTyped
    }
}

/**
 * The room around the field, read in layout so that the keyboard or a scroll moving it costs no
 * recomposition. It ends at the keyboard and the window's safe edge, and at the bars of the
 * [dev.voir.areca.foundation.layout.BaseLayout] the field is in, so the panel never covers them.
 */
private class PanelRooms(
    private val anchor: SuggestionAnchor,
    private val window: WindowInfo,
    private val bars: BaseLayoutBars?,
    private val keyboard: WindowInsets,
    private val safe: WindowInsets,
    private val density: Density,
    private val gap: Int,
    private val margin: Int,
) {
    val bounds: IntRect get() = anchor.bounds ?: IntRect.Zero
    val below: Int get() {
        val keyboardTop = window.containerSize.height - keyboard.getBottom(density)
        val end = bars?.clearBottom?.let { min(it, keyboardTop) } ?: keyboardTop
        return end - bounds.bottom - gap - margin
    }
    val above: Int get() {
        val safeTop = safe.getTop(density)
        val start = bars?.clearTop?.let { max(it, safeTop) } ?: safeTop
        return bounds.top - start - gap - margin
    }
}

/**
 * Lays the panel out as wide as the field. Under the field its height follows the rows but never
 * shrinks while it is open — it keeps the tallest the rows have been; above the field it keeps the
 * height it opened at. Either way it stops at the lesser of [maxHeightPx] and the room on its side,
 * where the list scrolls. The row that takes the typed text is pinned to the
 * bottom, the loading line drawn over the top.
 */
private fun MeasureScope.panelMeasure(
    list: List<Measurable>,
    use: List<Measurable>,
    line: List<Measurable>,
    rooms: PanelRooms,
    session: SuggestionPanelSession,
    maxHeightPx: Int,
    rowHeightPx: Int,
): MeasureResult {
    val width = rooms.bounds.width
    val below = rooms.below
    val above = rooms.above
    session.decideSide(below, above, needed = rowHeightPx * MinRows)
    val room = if (session.above) above else below
    val cap = min(maxHeightPx, room).coerceAtLeast(rowHeightPx)
    // Above the field the panel's bottom edge is held on the field, so a change of height would move
    // its top: it takes its height at the first layout, room for MinRows at least, and scrolls past it.
    val held = session.above && session.steadyHeight > 0
    val limit = if (held) min(session.steadyHeight, cap) else cap
    val fullWidth = Constraints.fixedWidth(width)

    val usePlaceable = use.firstOrNull()?.measure(fullWidth)
    val useHeight = usePlaceable?.height ?: 0
    val listPlaceable = list.first().measure(
        Constraints(minWidth = width, maxWidth = width, minHeight = 0, maxHeight = max(0, limit - useHeight)),
    )
    val natural = listPlaceable.height + useHeight
    val height = if (session.above) {
        if (!held) session.steadyHeight = min(max(natural, rowHeightPx * MinRows), cap)
        limit.coerceAtMost(session.steadyHeight)
    } else {
        session.steadyHeight = max(session.steadyHeight, natural)
        min(session.steadyHeight, cap).coerceAtLeast(natural)
    }
    val linePlaceable = line.firstOrNull()?.measure(fullWidth)

    return layout(width, height) {
        listPlaceable.place(0, 0)
        usePlaceable?.place(0, height - useHeight)
        linePlaceable?.place(0, 0)
    }
}

/** The rows: each section under its title, placeholders while the first results load, or "No matches". */
@Composable
private fun <Value> SuggestionList(
    rowHeight: MeasuredRowHeight,
    sections: List<SelectOptionSection<Value>>,
    typed: String,
    loading: Boolean,
    labels: SuggestionFieldLabels,
    onPick: (SelectOption<Value>) -> Unit,
    row: SuggestionRow<Value>,
) {
    val motion = ArecaTheme.motion
    // Rows fade as they come and go and slide to their new places; with reduced motion they snap.
    val fade: FiniteAnimationSpec<Float>? = if (motion.reduceMotion) null else motion.fast.tween(motion.fade)
    val move: FiniteAnimationSpec<IntOffset>? = if (motion.reduceMotion) null else motion.slide()
    LazyColumn(contentPadding = PaddingValues(vertical = ArecaTheme.spacing.xs)) {
        var any = false
        sections.forEach { section ->
            if (section.options.isEmpty()) return@forEach
            any = true
            val title = section.title
            if (title != null) {
                item(key = sectionHeaderKey(section.key), contentType = HeaderContentType) {
                    SelectFlowModalDefaults.SectionHeader(text = title, modifier = Modifier.animateItem(fade, move, fade))
                }
            }
            itemsIndexed(
                items = section.options,
                key = { _, option -> optionKey(section.key, option.key) },
                contentType = { _, _ -> RowContentType },
            ) { _, option ->
                Box(
                    modifier = Modifier
                        .animateItem(fade, move, fade)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            rowHeight.note(placeable.height)
                            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                        },
                ) {
                    row(option, typed, onPick)
                }
            }
        }
        if (!any) {
            if (loading) {
                item(key = LoadingKey) {
                    SkeletonGroup(
                        contentDescription = labels.loading,
                        modifier = Modifier
                            .animateItem(fade, null, fade)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        repeat(MinRows) { ListItemSkeleton(showSubtitle = false) }
                    }
                }
            } else if (typed.isNotEmpty()) {
                item(key = NoMatchesKey) {
                    ListItem(
                        modifier = Modifier
                            .animateItem(fade, null, fade)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        title = { Text(labels.noMatches, color = ArecaTheme.colors.fgMuted) },
                    )
                }
            }
        }
    }
}

/** The fewest rows the panel makes room for before it opens on the other side, and the placeholders while loading. */
internal const val MinRows: Int = 3

/** How small the panel is as it starts to grow in and when it has shrunk away. */
private const val HiddenScale = 0.95f

/** Thickness of the line drawn along the panel's top while newer suggestions load. */
private val LoadingLineThickness = 2.dp

private const val HeaderContentType = "suggestion-header"
private const val RowContentType = "suggestion-row"
private const val LoadingKey = "suggestion-loading"
private const val NoMatchesKey = "suggestion-no-matches"
