package dev.voir.areca.foundation.layout

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntRect

/**
 * Where the bars of the nearest [BaseLayout] cover its content, in window coordinates: what a panel
 * floating over the page keeps clear of. Written while the frame is laid out and read only in layout,
 * so a bar that grows with the keyboard relayouts its readers without recomposing them.
 */
internal class BaseLayoutBars {
    /** The frame's rectangle in the window, or `null` before it has been placed. */
    var frame: IntRect? by mutableStateOf(null)

    /** The top bar's height, in pixels. */
    var topHeight: Int by mutableIntStateOf(0)

    /** The bottom bar's height, in pixels — keyboard included when the bar rides on it. */
    var bottomHeight: Int by mutableIntStateOf(0)

    /** The window line the top bar ends at, or `null` with no frame placed. */
    val clearTop: Int? get() = frame?.let { it.top + topHeight }

    /** The window line the bottom bar starts at, or `null` with no frame placed. */
    val clearBottom: Int? get() = frame?.let { it.bottom - bottomHeight }
}

/** The bars of the [BaseLayout] around this point of the tree; `null` outside one. */
internal val LocalBaseLayoutBars: ProvidableCompositionLocal<BaseLayoutBars?> = staticCompositionLocalOf { null }
