package dev.voir.areca.foundation.field

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.voir.areca.foundation.layout.BaseLayout
import dev.voir.areca.theme.ArecaTheme
import dev.voir.areca.theme.ArecaThemeProvider
import kotlin.test.Test
import kotlin.test.assertTrue

/** A focused field scrolls fully into view, clear of the bar under the page. */
@OptIn(ExperimentalTestApi::class)
class FieldRevealTest {

    @Test
    fun `a focused field half under the bottom bar scrolls clear of it with a gap`() = runComposeUiTest {
        var gap = 0.dp
        setContent {
            ArecaThemeProvider {
                gap = ArecaTheme.spacing.xl3
                Box(Modifier.size(360.dp, 400.dp)) {
                    BaseLayout(
                        bottomBar = { Spacer(Modifier.fillMaxWidth().height(80.dp).testTag("bar")) },
                    ) { padding ->
                        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                            // Puts the field's top 20dp above the bar, the rest of it under.
                            Spacer(Modifier.height(280.dp))
                            var text by mutableStateOf("")
                            TextField(text, { text = it }, Modifier.fillMaxWidth().testTag("field"))
                            Spacer(Modifier.height(400.dp))
                        }
                    }
                }
            }
        }

        onNodeWithTag("field").performClick()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()

        val field = onNodeWithTag("field").getBoundsInRoot()
        val bar = onNodeWithTag("bar").getBoundsInRoot()
        assertTrue(field.bottom + gap <= bar.top + 0.5.dp, "field ends at ${field.bottom}, bar starts at ${bar.top}, gap $gap")
    }

    @Test
    fun `a focused field in a FieldGroup brings what the group draws under it clear of the bar`() =
        runComposeUiTest {
            var gap = 0.dp
            setContent {
                ArecaThemeProvider {
                    gap = ArecaTheme.spacing.xl3
                    Box(Modifier.size(360.dp, 400.dp)) {
                        BaseLayout(
                            bottomBar = { Spacer(Modifier.fillMaxWidth().height(80.dp).testTag("bar")) },
                        ) { padding ->
                            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                                // The field ends just above the bar; its chips and message under it.
                                Spacer(Modifier.height(200.dp))
                                var text by mutableStateOf("")
                                FieldGroup(label = "RAM", assistive = "In gigabytes", modifier = Modifier.testTag("group")) { scope ->
                                    Column {
                                        TextField(text, { text = it }, Modifier.fillMaxWidth().testTag("field"), field = scope)
                                        Spacer(Modifier.fillMaxWidth().height(40.dp).testTag("chips"))
                                    }
                                }
                                Spacer(Modifier.height(400.dp))
                            }
                        }
                    }
                }
            }

            onNodeWithTag("field").performClick()
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            val group = onNodeWithTag("group").getBoundsInRoot()
            val bar = onNodeWithTag("bar").getBoundsInRoot()
            assertTrue(group.bottom + gap <= bar.top + 0.5.dp, "group ends at ${group.bottom}, bar starts at ${bar.top}, gap $gap")
        }
}
