package dev.voir.areca.playground.foundation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.voir.areca.foundation.list.ListItem
import dev.voir.areca.foundation.list.ReorderHandle
import dev.voir.areca.foundation.list.ReorderableColumn
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.playground.showcase.ShowcaseScaffold
import dev.voir.areca.playground.showcase.section.EdgeCases
import dev.voir.areca.playground.showcase.section.Playground
import dev.voir.areca.playground.showcase.section.Recipes
import dev.voir.areca.playground.showcase.section.States

/** Showcase for [ReorderableColumn] and its [ReorderHandle]. */
@Composable
fun ReorderableColumnShowcase() = ShowcaseScaffold(
    title = "Reorderable column",
    summary = "Rows put in order by dragging a handle, or moved one place with the keyboard or a screen reader.",
    module = "foundation",
) {
    Playground {
        val enabled by booleanControl("enabled", default = true)
        val separated by booleanControl("separated", default = true, description = "Hairlines between rows while none is lifted.")

        preview {
            Shelves(listOf("Top shelf", "Middle shelf", "Bottom shelf", "Drawer"), enabled = enabled, separated = separated)
        }
    }

    States {
        variant("Default") { Shelves(listOf("Top shelf", "Bottom shelf")) }
        variant("Disabled") { Shelves(listOf("Top shelf", "Bottom shelf"), enabled = false) }
    }

    Recipes {
        recipe("Steps of a routine", "Subtitles and a value; the row's height follows its text.") {
            var steps by remember {
                mutableStateOf(listOf("Warm up" to "5 min", "Intervals" to "20 min", "Cool down" to "5 min"))
            }
            ReorderableColumn(items = steps, key = { it.first }, onMove = { from, to -> steps = steps.moved(from, to) }) { (name, time) ->
                ListItem(
                    title = { Text(name) },
                    subtitle = { Text("Step ${index + 1}") },
                    value = { Text(time) },
                    dragging = dragging,
                    trailing = { ReorderHandle() },
                )
            }
        }
    }

    EdgeCases {
        case("One row", "The handle is there but offers no move.") { Shelves(listOf("Only shelf")) }
        case(
            "Very long title",
            "The title wraps; the handle stays at the row's end.",
        ) {
            Shelves(listOf("A shelf with a name long enough to wrap onto a second line in a narrow column", "Bottom shelf"))
        }
    }
}

@Composable
private fun Shelves(initial: List<String>, enabled: Boolean = true, separated: Boolean = true) {
    var shelves by remember(initial) { mutableStateOf(initial) }
    ReorderableColumn(
        items = shelves,
        key = { it },
        onMove = { from, to -> shelves = shelves.moved(from, to) },
        enabled = enabled,
        separated = separated,
    ) { shelf ->
        ListItem(title = { Text(shelf) }, enabled = enabled, dragging = dragging, trailing = { ReorderHandle() })
    }
}

private fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }
