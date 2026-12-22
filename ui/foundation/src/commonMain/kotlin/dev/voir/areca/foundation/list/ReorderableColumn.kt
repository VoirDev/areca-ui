package dev.voir.areca.foundation.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import dev.voir.areca.foundation.icon.Icon
import dev.voir.areca.icon.BundledIcons
import dev.voir.areca.icon.Menu01
import dev.voir.areca.modifier.minimumTouchTarget
import dev.voir.areca.theme.ArecaTheme
import dev.voir.areca.theme.tween

/**
 * What a row of a [ReorderableColumn] knows about its place in the list.
 *
 * Draw the row with [dragging] passed to [ListItem] so a lifted row takes its dragging background,
 * and put a [ReorderHandle] in its trailing slot.
 */
@Stable
public interface ReorderableItemScope {
    /** The row's place in the list. */
    public val index: Int

    /** Whether the row is being dragged. */
    public val dragging: Boolean

    /**
     * Makes this element the row's drag handle: dragging it moves the row, and Up and Down, or the
     * accessibility actions [moveUp] and [moveDown] name, move it one place. [ReorderHandle] is
     * built on it; use it directly only for a handle drawn another way.
     *
     * @param label What the handle is called, for accessibility.
     * @param moveUp The accessibility action that moves the row one place up.
     * @param moveDown The accessibility action that moves the row one place down.
     */
    public fun Modifier.dragHandle(label: String, moveUp: String, moveDown: String): Modifier
}

/**
 * A group of rows the user puts in order by dragging a handle on each, drawn like a [ListItemColumn].
 *
 * A row is lifted by its handle and follows the finger; the rows it passes step aside to show where
 * it will land. On release [onMove] is called once with where the row was and where it goes, both
 * indices into [items] as it was. The column only reports the move: apply it to [items] at once, in
 * the same frame, or the row springs back until the new order arrives. Hold the new order locally
 * while saving it, and put the old one back when saving fails.
 *
 * Moves are among these rows only. For a tree, use one column per set of siblings, and let a row
 * draw its children under it: they move with it.
 *
 * Separators hide while a row is lifted, so no line runs across it.
 *
 * ```kotlin
 * var shelves by remember { mutableStateOf(listOf("Top", "Middle", "Bottom")) }
 * ReorderableColumn(
 *     items = shelves,
 *     key = { it },
 *     onMove = { from, to -> shelves = shelves.toMutableList().apply { add(to, removeAt(from)) } },
 * ) { shelf ->
 *     ListItem(
 *         title = { Text(shelf) },
 *         dragging = dragging,
 *         trailing = { ReorderHandle() },
 *     )
 * }
 * ```
 *
 * @param items The rows, in their order.
 * @param key A stable key for each row, kept as the row moves.
 * @param onMove Called on release, and on a keyboard or accessibility move, with the row's index
 * and the index it moves to.
 * @param modifier Modifier applied to the group.
 * @param listStyle Colors of the group's surface: background, border and separators.
 * @param listSize Metrics of the group's surface: shape, border width and separator geometry.
 * @param separated Whether to draw separators between the rows while none is lifted.
 * @param enabled Whether the rows accept input; `false` also stops reordering.
 * @param row One row, drawn in a [ReorderableItemScope].
 */
@Composable
public fun <T> ReorderableColumn(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    listStyle: ListStyle = LocalListStyle.current ?: ListStyle.Default,
    listSize: ListSize = LocalListSize.current ?: ListSize.Default,
    separated: Boolean = true,
    enabled: Boolean = true,
    row: @Composable ReorderableItemScope.(item: T) -> Unit,
) {
    val state = remember { ReorderState() }
    val keys = items.map(key)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentKeys by rememberUpdatedState(keys)
    val currentEnabled by rememberUpdatedState(enabled)
    val haptics = LocalHapticFeedback.current
    val motion = ArecaTheme.motion

    val from = state.draggingKey?.let(keys::indexOf)?.takeIf { it >= 0 }
    val target = from?.let { state.target(keys, it) }

    ListItemColumn(
        modifier = modifier,
        listStyle = listStyle,
        listSize = listSize,
        separated = separated && from == null,
        enabled = enabled,
    ) {
        items.forEachIndexed { index, item ->
            val itemKey = keys[index]
            key(itemKey) {
                val lifted = index == from
                // A row the lifted one passed steps over by the lifted row's height.
                val shift = when {
                    from == null || target == null || lifted -> 0f
                    index in (from + 1)..target -> -state.height(keys[from]).toFloat()
                    index in target until from -> state.height(keys[from]).toFloat()
                    else -> 0f
                }
                // Rows step aside smoothly while one is lifted, and settle at once when it lands.
                val stepped by animateFloatAsState(
                    targetValue = shift,
                    animationSpec = if (from == null) snap() else motion.medium.tween(motion.standard),
                    label = "reorder shift",
                )
                val scope = remember(itemKey) {
                    ReorderableRow(
                        state = state,
                        key = itemKey,
                        start = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                        move = { to ->
                            val at = currentKeys.indexOf(itemKey)
                            if (currentEnabled && at >= 0 && to in currentKeys.indices && to != at) currentOnMove(at, to)
                        },
                        drop = { at, to -> if (at != to) currentOnMove(at, to) },
                        keys = { currentKeys },
                        enabled = { currentEnabled },
                    )
                }
                scope.index = index
                scope.dragging = lifted
                Box(
                    Modifier
                        .onSizeChanged { state.heights[itemKey] = it.height }
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer { translationY = if (lifted) state.offset else stepped },
                ) {
                    scope.row(item)
                }
            }
        }
    }
}

/**
 * The drag handle of a [ReorderableColumn] row: three lines in a touch target, for a row's trailing
 * slot. Drag it to move the row; focused, Up and Down move it one place, and a screen reader offers
 * the same moves as actions.
 *
 * @param modifier Modifier applied to the handle.
 * @param labels The handle's words; the app's [LocalReorderableColumnLabels] by default.
 */
@Composable
public fun ReorderableItemScope.ReorderHandle(
    modifier: Modifier = Modifier,
    labels: ReorderableColumnLabels = LocalReorderableColumnLabels.current ?: ReorderableColumnLabels.English,
) {
    Box(
        modifier = modifier
            .minimumTouchTarget(ArecaTheme.sizing.touchTarget)
            .dragHandle(labels.handle, labels.moveUp, labels.moveDown),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = BundledIcons.Menu01,
            contentDescription = null,
            tint = ArecaTheme.colors.fgMuted,
            modifier = Modifier.alpha(if (dragging) 1f else HandleRestAlpha),
        )
    }
}

/** How strong the handle's lines are at rest: quieter than the row's copy. */
private const val HandleRestAlpha = 0.8f

/** Which row is lifted, how far it has moved, and how tall each row is. */
@Stable
private class ReorderState {
    var draggingKey by mutableStateOf<Any?>(null)
    var offset by mutableFloatStateOf(0f)
    val heights = mutableStateMapOf<Any, Int>()

    fun height(key: Any): Int = heights[key] ?: 0

    /** Where the lifted row at [from] lands: past every row whose middle its middle has crossed. */
    fun target(keys: List<Any>, from: Int): Int {
        var target = from
        if (offset > 0) {
            var travelled = 0f
            for (i in from + 1 until keys.size) {
                val next = height(keys[i])
                if (offset > travelled + next / 2f) target = i else break
                travelled += next
            }
        } else if (offset < 0) {
            var travelled = 0f
            for (i in from - 1 downTo 0) {
                val previous = height(keys[i])
                if (-offset > travelled + previous / 2f) target = i else break
                travelled += previous
            }
        }
        return target
    }
}

private class ReorderableRow(
    private val state: ReorderState,
    private val key: Any,
    private val start: () -> Unit,
    private val move: (to: Int) -> Unit,
    private val drop: (from: Int, to: Int) -> Unit,
    private val keys: () -> List<Any>,
    private val enabled: () -> Boolean,
) : ReorderableItemScope {
    override var index: Int by mutableStateOf(0)
    override var dragging: Boolean by mutableStateOf(false)

    /** Where the handle is; the finger is followed in the root's coordinates, since the handle moves with it. */
    private var handle: LayoutCoordinates? = null

    /** The finger's height in the root when the drag started. */
    private var startY = 0f

    private fun rootY(local: androidx.compose.ui.geometry.Offset): Float =
        handle?.takeIf { it.isAttached }?.localToRoot(local)?.y ?: local.y

    override fun Modifier.dragHandle(label: String, moveUp: String, moveDown: String): Modifier = this
        .semantics {
            contentDescription = label
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction(moveUp) { move(index - 1); true })
                if (index < keys().lastIndex) add(CustomAccessibilityAction(moveDown) { move(index + 1); true })
            }
        }
        .onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (event.key) {
                Key.DirectionUp -> index > 0 && run { move(index - 1); true }
                Key.DirectionDown -> index < keys().lastIndex && run { move(index + 1); true }
                else -> false
            }
        }
        .focusable()
        .onGloballyPositioned { handle = it }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { position ->
                    if (!enabled()) return@detectDragGestures
                    startY = rootY(position)
                    state.draggingKey = key
                    state.offset = 0f
                    start()
                },
                onDrag = { change, _ ->
                    if (state.draggingKey != key) return@detectDragGestures
                    change.consume()
                    state.offset = rootY(change.position) - startY
                },
                onDragEnd = { finish(commit = true) },
                onDragCancel = { finish(commit = false) },
            )
        }

    private fun finish(commit: Boolean) {
        if (state.draggingKey != key) return
        val all = keys()
        val from = all.indexOf(key)
        val to = if (from >= 0) state.target(all, from) else from
        state.draggingKey = null
        state.offset = 0f
        if (commit && from >= 0) drop(from, to)
    }
}
