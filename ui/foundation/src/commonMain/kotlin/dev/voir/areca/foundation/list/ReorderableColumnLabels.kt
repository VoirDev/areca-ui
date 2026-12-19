package dev.voir.areca.foundation.list

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/**
 * The words of a [ReorderableColumn]'s handle.
 *
 * The library ships no localization, so the words are parameters: pass your own translations once
 * through [LocalReorderableColumnLabels], or [English] for an English-only product.
 *
 * @property handle Accessibility label of a row's drag handle.
 * @property moveUp The handle's accessibility action that moves its row one place up.
 * @property moveDown The handle's accessibility action that moves its row one place down.
 */
@Immutable
public data class ReorderableColumnLabels(
    public val handle: String,
    public val moveUp: String,
    public val moveDown: String,
) {
    /** Ready-made label sets. */
    public companion object {
        /** English wording. */
        public val English: ReorderableColumnLabels = ReorderableColumnLabels(
            handle = "Reorder",
            moveUp = "Move up",
            moveDown = "Move down",
        )
    }
}

/** The app's [ReorderableColumnLabels], provided once; `null` falls back to [ReorderableColumnLabels.English]. */
public val LocalReorderableColumnLabels: ProvidableCompositionLocal<ReorderableColumnLabels?> =
    compositionLocalOf { null }
