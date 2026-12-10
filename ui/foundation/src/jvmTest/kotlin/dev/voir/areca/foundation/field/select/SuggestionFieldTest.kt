package dev.voir.areca.foundation.field.select

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import dev.voir.areca.foundation.field.FieldGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import dev.voir.areca.foundation.layout.BaseLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.assertTrue
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** How [SuggestionField] opens, keeps its size and rows, and what a pick, the keyboard and clear do. */
@OptIn(ExperimentalTestApi::class)
class SuggestionFieldTest {
    private val popular = listOf("Lenovo", "Bosch", "Makita")
    private val known = listOf("Leica", "LG", "Lego", "Lenovo", "Bosch", "Braun", "Makita", "Miele")

    private fun option(name: String) = SelectOption(key = name, value = name, label = name)

    private val popularSection = SelectOptionSection(key = "popular", title = "Popular", options = popular.map(::option))

    private fun sectionsFor(text: String): List<SelectOptionSection<String>> {
        val typed = text.trim()
        if (typed.isEmpty()) return listOf(popularSection)
        return listOf(
            SelectOptionSection(
                key = "known",
                title = "Brands",
                options = known.filter { it.contains(typed, ignoreCase = true) }.map(::option),
            ),
        )
    }

    private val androidx.compose.ui.test.SemanticsNodeInteractionsProvider.field: SemanticsNodeInteraction
        get() = onNode(hasSetTextAction())

    @Test
    fun `focus opens the popular options before anything is typed`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                SuggestionField(text, { text = it }, sectionsFor(text), { text = it.label })
            }
        }

        field.performClick()
        waitForIdle()

        onNodeWithText("Popular").assertIsDisplayed()
        onNodeWithText("Makita").assertIsDisplayed()
    }

    @Test
    fun `a pick fills the field and closes the panel until the next edit`() = runComposeUiTest {
        var text by mutableStateOf("")
        var picked: String? = null
        setContent {
            ArecaThemeProvider {
                SuggestionField(text, { text = it }, sectionsFor(text), { picked = it.value; text = it.label })
            }
        }

        field.performClick()
        field.performTextInput("le")
        onNodeWithText("Brands").assertIsDisplayed()
        onNodeWithText("Lego").performClick()
        waitForIdle()

        assertEquals("Lego", picked)
        assertEquals("Lego", text)
        onNodeWithText("Brands").assertDoesNotExist()

        field.performTextReplacement("Le")
        onNodeWithText("Brands").assertIsDisplayed()
    }

    @Test
    fun `nothing matching says so and offers the typed text`() = runComposeUiTest {
        var text by mutableStateOf("")
        var used: String? = null
        setContent {
            ArecaThemeProvider {
                SuggestionField(text, { text = it }, sectionsFor(text), { text = it.label }, onUseTyped = { used = it })
            }
        }

        field.performClick()
        field.performTextInput("Zanussi ")
        onNodeWithText("No matches").assertIsDisplayed()
        onNodeWithText("Use “Zanussi”").performClick()

        assertEquals("Zanussi", used)
    }

    @Test
    fun `loading keeps the current rows and draws placeholders only when there are none`() = runComposeUiTest {
        var loading by mutableStateOf(false)
        var sections by mutableStateOf(listOf(popularSection))
        setContent {
            ArecaThemeProvider {
                SuggestionField("", {}, sections, {}, loading = loading)
            }
        }

        field.performClick()
        loading = true
        waitForIdle()
        onNodeWithText("Lenovo").assertIsDisplayed()
        onNodeWithContentDescription("Loading suggestions").assertExists()

        sections = emptyList()
        waitForIdle()
        onNodeWithText("Lenovo").assertDoesNotExist()
        onNodeWithContentDescription("Loading suggestions").assertExists()
    }

    @Test
    fun `the panel keeps its height while the matches narrow`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                Box(Modifier.size(400.dp, 900.dp)) {
                    SuggestionField(text, { text = it }, sectionsFor(text), { text = it.label }, onUseTyped = {})
                }
            }
        }

        field.performClick()
        field.performTextInput("l")
        mainClock.advanceTimeBy(1_000)
        val wide = onNodeWithText("Use “l”").fetchSemanticsNode().boundsInRoot.bottom

        field.performTextInput("ei")
        mainClock.advanceTimeBy(1_000)
        onNodeWithText("Leica").assertIsDisplayed()
        val narrow = onNodeWithText("Use “lei”").fetchSemanticsNode().boundsInRoot.bottom

        assertEquals(wide, narrow)
    }

    @Test
    fun `the keyboard action takes the exact option, otherwise the typed text`() = runComposeUiTest {
        var text by mutableStateOf("")
        var picked: String? = null
        var used: String? = null
        setContent {
            ArecaThemeProvider {
                SuggestionField(
                    text,
                    { text = it },
                    sectionsFor(text),
                    { picked = it.value },
                    onUseTyped = { used = it },
                )
            }
        }

        field.performClick()
        field.performTextInput("lego")
        field.performImeAction()
        assertEquals("Lego", picked)
        assertNull(used)

        field.performTextReplacement("Zanussi")
        field.performImeAction()
        assertEquals("Zanussi", used)
    }

    @Test
    fun `clear empties the field and Escape closes the panel`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                SuggestionField(text, { text = it }, sectionsFor(text), { text = it.label })
            }
        }

        field.performClick()
        field.performTextInput("le")
        onNodeWithContentDescription("Clear").performClick()
        assertEquals("", text)
        onNodeWithText("Popular").assertIsDisplayed()

        field.performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        onNodeWithText("Popular").assertDoesNotExist()
    }

    @Test
    fun `a change of loading alone recomposes no row`() = runComposeUiTest {
        var loading by mutableStateOf(false)
        val compositions = mutableMapOf<String, Int>()
        val section = SelectOptionSection(
            key = "popular",
            title = "Popular",
            options = popular.map { name ->
                SelectOption(
                    key = name,
                    value = name,
                    label = name,
                    leading = { SideEffect { compositions[name] = (compositions[name] ?: 0) + 1 } },
                )
            },
        )
        val sections = listOf(section)
        setContent {
            ArecaThemeProvider {
                SuggestionField("", {}, sections, {}, loading = loading)
            }
        }

        field.performClick()
        waitForIdle()
        val before = compositions.toMap()
        assertEquals(popular.toSet(), before.keys)

        loading = true
        waitForIdle()
        loading = false
        waitForIdle()

        assertEquals(before, compositions.toMap())
    }

    @Test
    fun `right to left, the panel lines up with the field's right edge`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                        SuggestionField(
                            text,
                            { text = it },
                            sectionsFor(text),
                            { text = it.label },
                            modifier = Modifier.width(300.dp).testTag("field"),
                        )
                    }
                }
            }
        }

        field.performClick()
        waitForIdle()

        val fieldBounds = onNodeWithTag("field").fetchSemanticsNode().boundsInWindow
        val row = onNodeWithText("Lenovo").fetchSemanticsNode().boundsInWindow
        assertEquals(fieldBounds.right, row.right, absoluteTolerance = 1f)
        assertTrue(row.top >= fieldBounds.bottom)
    }

    @Test
    fun `a field near the bottom opens its panel above it`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                    SuggestionField(
                        text,
                        { text = it },
                        sectionsFor(text),
                        { text = it.label },
                        modifier = Modifier.width(300.dp).testTag("field"),
                    )
                }
            }
        }

        field.performClick()
        waitForIdle()

        val fieldBounds = onNodeWithTag("field").fetchSemanticsNode().boundsInWindow
        val row = onNodeWithText("Makita").fetchSemanticsNode().boundsInWindow
        assertTrue(row.bottom <= fieldBounds.top, "row $row should sit above the field $fieldBounds")
    }

    @Test
    fun `above the field the panel keeps its top edge while rows arrive`() = runComposeUiTest {
        var text by mutableStateOf("")
        var sections by mutableStateOf(listOf(SelectOptionSection("known", null, listOf(option("Lenovo")))))
        setContent {
            ArecaThemeProvider {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                    SuggestionField(text, { text = it }, sections, { text = it.label }, modifier = Modifier.width(300.dp))
                }
            }
        }

        field.performClick()
        waitForIdle()
        val before = onNodeWithText("Lenovo").fetchSemanticsNode().boundsInWindow

        sections = listOf(SelectOptionSection("known", null, known.map(::option)))
        waitForIdle()
        val after = onNodeWithText("Lenovo").fetchSemanticsNode().boundsInWindow

        assertEquals(before.top, after.top, "the first row moved from $before to $after")
    }

    @Test
    fun `the panel never covers the bottom bar of its BaseLayout`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                BaseLayout(
                    bottomBar = { Spacer(Modifier.fillMaxWidth().height(200.dp).testTag("bar")) },
                ) { padding ->
                    Column(Modifier.padding(padding).fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                        SuggestionField(
                            text,
                            { text = it },
                            sectionsFor(text),
                            { text = it.label },
                            modifier = Modifier.width(300.dp).testTag("field"),
                        )
                    }
                }
            }
        }

        field.performClick()
        waitForIdle()

        val bar = onNodeWithTag("bar").fetchSemanticsNode().boundsInWindow
        for (name in popular) {
            val row = onNodeWithText(name).fetchSemanticsNode().boundsInWindow
            assertTrue(row.bottom <= bar.top, "row $name at $row reaches into the bar at $bar")
        }
    }

    @Test
    fun `inside a FieldGroup the panel opens with the group in view above the bar`() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            ArecaThemeProvider {
                Box(Modifier.size(360.dp, 640.dp)) {
                    BaseLayout(
                        bottomBar = { Spacer(Modifier.fillMaxWidth().height(80.dp).testTag("bar")) },
                    ) { padding ->
                        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                            // Puts the field near the bar, its chips under it.
                            Spacer(Modifier.height(400.dp))
                            FieldGroup(label = "Brand", assistive = "Or type your own") { scope ->
                                Column {
                                    SuggestionField(
                                        text,
                                        { text = it },
                                        sectionsFor(text),
                                        { text = it.label },
                                        modifier = Modifier.fillMaxWidth(),
                                        field = scope,
                                    )
                                    // Taller than the panel, so the group's area and the panel's
                                    // room each reach past the other.
                                    Spacer(Modifier.fillMaxWidth().height(260.dp).testTag("chips"))
                                }
                            }
                            Spacer(Modifier.height(600.dp))
                        }
                    }
                }
            }
        }

        field.performClick()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()

        val bar = onNodeWithTag("bar").fetchSemanticsNode().boundsInWindow
        val chips = onNodeWithTag("chips").fetchSemanticsNode().boundsInWindow
        assertTrue(chips.bottom <= bar.top, "chips at $chips reach into the bar at $bar")
        for (name in popular) {
            val row = onNodeWithText(name).fetchSemanticsNode().boundsInWindow
            assertTrue(row.bottom <= bar.top, "row $name at $row reaches into the bar at $bar")
        }
    }

    @Test
    fun `while it closes the panel keeps what it showed and takes no second pick`() = runComposeUiTest {
        var text by mutableStateOf("")
        var picks = 0
        setContent {
            ArecaThemeProvider {
                SuggestionField(text, { text = it }, sectionsFor(text), { picks++; text = it.label })
            }
        }

        field.performClick()
        waitForIdle()
        mainClock.autoAdvance = false
        onNodeWithText("Bosch").performClick()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()

        // "Bosch" now filters to "Bosch" only, yet the leaving panel still lists the popular three.
        onNodeWithText("Makita").assertExists()
        onNodeWithText("Makita").performClick()
        mainClock.autoAdvance = true
        waitForIdle()

        assertEquals(1, picks)
        assertEquals("Bosch", text)
        onNodeWithText("Makita").assertDoesNotExist()
    }

    @Test
    fun `a field focused as it first appears opens its panel`() = runComposeUiTest {
        setContent {
            ArecaThemeProvider {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                SuggestionField("", {}, listOf(popularSection), {}, modifier = Modifier.focusRequester(focus))
            }
        }

        waitForIdle()
        onNodeWithText("Popular").assertIsDisplayed()
    }

    @Test
    fun `the panel shows maxVisibleRows one-line rows and scrolls the rest`() = runComposeUiTest {
        val six = SelectOptionSection(key = "brands", title = null, options = known.take(6).map(::option))
        setContent {
            ArecaThemeProvider {
                Box(Modifier.size(400.dp, 900.dp)) {
                    SuggestionField("", {}, listOf(six), {}, maxVisibleRows = 5)
                }
            }
        }

        field.performClick()
        waitForIdle()

        for (name in known.take(5)) onNodeWithText(name).assertIsDisplayed()
        // Past the fifth row: not laid out by the lazy list, or cut off at the panel's bottom edge.
        val fifth = onNodeWithText(known[4]).fetchSemanticsNode().boundsInRoot.height
        val sixth = onAllNodesWithText(known[5]).fetchSemanticsNodes()
        assertTrue(sixth.isEmpty() || sixth.single().boundsInRoot.height < fifth)
    }

    @Test
    fun `a custom row draws the app's content and picks through onPick`() = runComposeUiTest {
        var text by mutableStateOf("")
        var picked: String? = null
        setContent {
            ArecaThemeProvider {
                SuggestionField(
                    value = text,
                    onValueChange = { text = it },
                    sections = sectionsFor(text),
                    onSuggestionSelect = { picked = it.value },
                    row = { option, typed, onPick ->
                        dev.voir.areca.foundation.list.ListItem(
                            title = { dev.voir.areca.foundation.text.Text("${option.label} · typed “$typed”") },
                            onClick = { onPick(option) },
                        )
                    },
                )
            }
        }

        field.performClick()
        field.performTextInput("lego")
        onNodeWithText("Lego · typed “lego”").performClick()

        assertEquals("Lego", picked)
    }
}
