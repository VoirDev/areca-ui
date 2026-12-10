package dev.voir.areca.foundation.field

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import dev.voir.areca.theme.ArecaTheme
import kotlinx.coroutines.flow.collectLatest

/** The field's size as last laid out; a plain holder, read only when the field is revealed. */
private class RevealedSize {
    var size: IntSize = IntSize.Zero
}

/**
 * Whether the content is inside a [FieldGroup], which reveals itself — and the field with it — while
 * anything in it holds focus. A field there reveals nothing of its own, so the page scrolls once.
 */
internal val LocalRevealedByFieldGroup: ProvidableCompositionLocal<Boolean> =
    staticCompositionLocalOf { false }

/**
 * Scrolls the whole field into view while it is [focused]: its box, the room a label above it takes,
 * and a gap under it, so a bar or the keyboard below does not touch it. A text field on its own only
 * keeps the line with the cursor in view.
 *
 * It runs when focus arrives and again whenever the keyboard's height changes, once the keyboard has
 * held still for a frame — not on each frame of the keyboard sliding in. Inside a [FieldGroup] it
 * does nothing: the group reveals itself, and the field with it.
 *
 * @param focused Whether the field holds focus.
 * @param labelAbove Whether to keep room above the field for a label drawn over it; a [FieldGroup]
 *   holds its label.
 */
@Composable
internal fun Modifier.revealWhileFocused(focused: Boolean, labelAbove: Boolean = true): Modifier {
    if (LocalRevealedByFieldGroup.current) return this
    val requester = remember { BringIntoViewRequester() }
    val laidOut = remember { RevealedSize() }
    val density = LocalDensity.current
    val gap = with(density) { ArecaTheme.spacing.xl3.toPx() }
    val labelRoom = if (labelAbove) with(density) { ArecaTheme.spacing.xl4.toPx() } else 0f
    val keyboard = WindowInsets.ime
    LaunchedEffect(focused) {
        if (!focused) return@LaunchedEffect
        snapshotFlow { keyboard.getBottom(density) }.collectLatest {
            // Two frames with the same keyboard height: it has stopped moving, and the layout that
            // follows its last step has run.
            withFrameNanos {}
            withFrameNanos {}
            val size = laidOut.size
            requester.bringIntoView(Rect(0f, -labelRoom, size.width.toFloat(), size.height + gap))
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onSizeChanged { laidOut.size = it }
}
