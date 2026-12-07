package dev.voir.areca.foundation.field.select

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/**
 * The words of a [SuggestionField].
 *
 * The library ships no localization, so the words are parameters: pass your own translations once
 * through [LocalSuggestionFieldLabels], or [English] for an English-only product.
 *
 * @property useTyped Caption of the row that takes the typed text as it is: "Use “Lenovo”".
 * @property noMatches Line shown when nothing fits the typed text.
 * @property loading Read by assistive technology while suggestions are being fetched.
 * @property clear Accessibility label of the control that empties the field.
 * @property expanded Read while the suggestions are open.
 * @property collapsed Read while the suggestions are closed.
 */
@Immutable
public data class SuggestionFieldLabels(
    public val useTyped: (String) -> String,
    public val noMatches: String,
    public val loading: String,
    public val clear: String,
    public val expanded: String,
    public val collapsed: String,
) {
    /** Ready-made label sets. */
    public companion object {
        /** English wording. */
        public val English: SuggestionFieldLabels = SuggestionFieldLabels(
            useTyped = { typed -> "Use “$typed”" },
            noMatches = "No matches",
            loading = "Loading suggestions",
            clear = "Clear",
            expanded = "Expanded",
            collapsed = "Collapsed",
        )
    }
}

/** The app's [SuggestionFieldLabels], provided once; `null` falls back to [SuggestionFieldLabels.English]. */
public val LocalSuggestionFieldLabels: ProvidableCompositionLocal<SuggestionFieldLabels?> =
    compositionLocalOf { null }
