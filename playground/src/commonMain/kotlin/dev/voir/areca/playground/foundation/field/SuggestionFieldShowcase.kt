package dev.voir.areca.playground.foundation.field

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.voir.areca.foundation.field.FieldGroup
import dev.voir.areca.foundation.field.FieldStatus
import dev.voir.areca.foundation.field.FieldStyle
import dev.voir.areca.foundation.field.select.SelectOption
import dev.voir.areca.foundation.field.select.SelectOptionSection
import dev.voir.areca.foundation.field.select.SuggestionField
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.playground.showcase.ShowcaseScaffold
import dev.voir.areca.playground.showcase.section.EdgeCases
import dev.voir.areca.playground.showcase.section.Playground
import dev.voir.areca.playground.showcase.section.Recipes
import dev.voir.areca.playground.showcase.section.States
import dev.voir.areca.playground.showcase.section.VariantLayout
import dev.voir.areca.playground.showcase.section.Variants
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/** Brands the user has used before, with how many of their items carry each. */
private val Recent = listOf("Bosch" to 4, "Lenovo" to 2, "Makita" to 1)

private val Brands = listOf(
    "Apple", "Asus", "Bosch", "Braun", "Canon", "Dell", "Dyson", "HP", "Leica", "Lego", "Lenovo", "LG",
    "Logitech", "Makita", "Miele", "Nikon", "Philips", "Samsung", "Siemens", "Sony",
)

// Built once and reused: a row whose option instance stays the same is not recomposed.
private val RecentOptions = Recent.associate { (name, items) ->
    name to SelectOption(key = name, value = name, label = name, description = "$items items")
}
private val BrandOptions = Brands.associateWith { SelectOption(key = it, value = it, label = it) }

/** The user's brands that contain [typed], then the catalogue's that start with it, then the rest. */
private fun brandSections(typed: String, showRecent: Boolean): List<SelectOptionSection<String>> {
    val recent = if (showRecent) Recent.map { it.first }.filter { it.contains(typed, ignoreCase = true) } else emptyList()
    val known = if (typed.isEmpty()) {
        listOf("Apple", "Samsung", "Sony").filter { it !in recent }
    } else {
        Brands.filter { it.contains(typed, ignoreCase = true) && it !in recent }
            .sortedBy { !it.startsWith(typed, ignoreCase = true) }
    }
    return listOf(
        SelectOptionSection(key = "recent", title = "Recent", options = recent.map(RecentOptions::getValue)),
        SelectOptionSection(key = "brands", title = if (typed.isEmpty()) "Popular" else "Brands", options = known.map(BrandOptions::getValue)),
    )
}

/** How long the simulated brand source takes to answer. */
private enum class SourceDelay(val millis: Long) { Instant(0), Fast(300), Slow(1_200) }

/** What the simulated source last answered, and whether a newer answer is on its way. */
private class BrandSuggestions(initial: List<SelectOptionSection<String>>) {
    var sections by mutableStateOf(initial)
    var loading by mutableStateOf(false)
}

/**
 * Feeds [text] to a simulated brand source the way an app feeds its own: debounced, the previous
 * request cancelled by the next, the previous answer kept while the next loads.
 */
@Composable
private fun rememberBrandSuggestions(text: String, delayBy: SourceDelay, showRecent: Boolean): BrandSuggestions {
    val suggestions = remember { BrandSuggestions(brandSections(text.trim(), showRecent)) }
    val current by rememberUpdatedState(text)
    LaunchedEffect(delayBy, showRecent) {
        snapshotFlow { current.trim() }.distinctUntilChanged().collectLatest { typed ->
            if (delayBy != SourceDelay.Instant) {
                suggestions.loading = true
                delay(DebounceMillis)
                delay(delayBy.millis)
            }
            suggestions.sections = brandSections(typed, showRecent)
            suggestions.loading = false
        }
    }
    return suggestions
}

/** How long typing has to pause before the source is asked. */
private const val DebounceMillis = 150L

/** Showcase for [SuggestionField]. */
@Composable
fun SuggestionFieldShowcase() = ShowcaseScaffold(
    title = "Suggestion field",
    summary = "Free text with recent and matching values in a panel floating under it.",
    module = "foundation",
) {
    Playground(description = "Focus the field, then type \"le\": the panel keeps its size and its rows while the source answers.") {
        val delayBy by enumControl(
            key = "source delay",
            default = SourceDelay.Fast,
            options = SourceDelay.entries,
            optionLabel = { it.name },
        )
        val showRecent by booleanControl("recent section", default = true)
        val offerTyped by booleanControl("onUseTyped", default = true)
        val rows by numberControl(
            key = "maxVisibleRows",
            default = 5f,
            range = 3f..8f,
            step = 1f,
            format = { it.toInt().toString() },
        )
        val status by enumControl(
            key = "status",
            default = FieldStatus.Default,
            options = FieldStatus.entries,
            optionLabel = { it.name },
        )
        val enabled by booleanControl("enabled", default = true)

        preview {
            var text by remember { mutableStateOf("") }
            val suggestions = rememberBrandSuggestions(text, delayBy, showRecent)
            SuggestionField(
                value = text,
                onValueChange = { text = it },
                sections = suggestions.sections,
                onSuggestionSelect = { text = it.label },
                modifier = Modifier.fillMaxWidth(),
                loading = suggestions.loading,
                onUseTyped = if (offerTyped) ({ text = it }) else null,
                maxVisibleRows = rows.toInt(),
                status = status,
                enabled = enabled,
                placeholder = { Text("e.g. Bosch") },
            )
        }
    }

    Variants(
        title = "Styles",
        description = "Same style presets as the other fields; the panel keeps the dropdown look.",
        layout = VariantLayout.Vertical,
    ) {
        variant("Outlined") { SampleSuggestion(style = FieldStyle.outlined()) }
        variant("Soft") { SampleSuggestion(style = FieldStyle.soft()) }
        variant("Filled") { SampleSuggestion(style = FieldStyle.filled()) }
        variant("Underlined") { SampleSuggestion(style = FieldStyle.underlined()) }
    }

    States(layout = VariantLayout.Vertical) {
        variant("Empty") { SampleSuggestion() }
        variant("Filled") { SampleSuggestion(initial = "Bosch") }
        variant("Disabled") { SampleSuggestion(initial = "Bosch", enabled = false) }
        for (status in FieldStatus.entries.filter { it != FieldStatus.Default }) {
            variant(status.name) { SampleSuggestion(initial = "Bosch", status = status) }
        }
    }

    Recipes {
        recipe(
            name = "Brand in an item form",
            description = "Inside a FieldGroup, with Next moving on: the keyboard's action takes the equal brand or the typed one.",
        ) {
            var text by remember { mutableStateOf("") }
            val suggestions = rememberBrandSuggestions(text, SourceDelay.Fast, showRecent = true)
            FieldGroup(label = "Brand", modifier = Modifier.fillMaxWidth()) { field ->
                SuggestionField(
                    value = text,
                    onValueChange = { text = it },
                    sections = suggestions.sections,
                    onSuggestionSelect = { text = it.label },
                    modifier = Modifier.fillMaxWidth(),
                    loading = suggestions.loading,
                    onUseTyped = { text = it },
                    field = field,
                    placeholder = { Text("e.g. Bosch, Lenovo") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
        }
    }

    EdgeCases {
        case(
            name = "Nothing matches",
            expectation = "The panel says so and pins the row that takes the typed text; it does not collapse.",
        ) {
            SampleSuggestion(initial = "Zanussi")
        }
        case(
            name = "Slow source",
            expectation = "Placeholders stand in until the first answer; after that, the rows stay under a loading line.",
        ) {
            var text by remember { mutableStateOf("") }
            val suggestions = rememberBrandSuggestions(text, SourceDelay.Slow, showRecent = false)
            SuggestionField(
                value = text,
                onValueChange = { text = it },
                sections = suggestions.sections,
                onSuggestionSelect = { text = it.label },
                modifier = Modifier.fillMaxWidth(),
                loading = suggestions.loading,
                placeholder = { Text("e.g. Bosch") },
            )
        }
        case(
            name = "Narrow container",
            expectation = "Constrained to 200dp: the panel is as wide as the field and long labels ellipsise.",
        ) {
            SampleSuggestion(modifier = Modifier.width(200.dp))
        }
    }
}

@Composable
private fun SampleSuggestion(
    modifier: Modifier = Modifier.fillMaxWidth(),
    style: FieldStyle = FieldStyle.outlined(),
    status: FieldStatus = FieldStatus.Default,
    initial: String = "",
    enabled: Boolean = true,
) {
    var text by remember { mutableStateOf(initial) }
    val suggestions = rememberBrandSuggestions(text, SourceDelay.Instant, showRecent = true)
    SuggestionField(
        value = text,
        onValueChange = { text = it },
        sections = suggestions.sections,
        onSuggestionSelect = { text = it.label },
        modifier = modifier,
        onUseTyped = { text = it },
        style = style,
        status = status,
        enabled = enabled,
        placeholder = { Text("e.g. Bosch") },
    )
}
