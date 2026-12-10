package dev.voir.areca.playground

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.voir.areca.foundation.field.FieldGroup
import dev.voir.areca.foundation.field.select.SelectOption
import dev.voir.areca.foundation.field.select.SelectOptionSection
import dev.voir.areca.foundation.field.select.SuggestionField
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.theme.ArecaTheme
import dev.voir.areca.theme.ArecaThemeProvider
import dev.voir.areca.window.InputMode
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/** Logical size of the scene the field is rendered in. */
private const val WIDTH = 390
private const val HEIGHT = 560

/** Pixel density the scenes are rasterised at. */
private const val DENSITY = 2f

/** Where the rendered scenes are written. */
private val OUTPUT = File(System.getProperty("render.out") ?: "build/screens")

private fun brand(label: String, description: String? = null) =
    SelectOption(key = label, value = label, label = label, description = description)

/**
 * Renders a focused [SuggestionField] with its panel open, after the opening animation has run.
 *
 * @param name File name, without the extension.
 * @param dark Whether to render in the dark theme.
 * @param content The field; it must apply the given modifier so it can take focus.
 */
@OptIn(ExperimentalComposeUiApi::class)
private fun render(name: String, dark: Boolean, content: @Composable (Modifier) -> Unit) {
    ImageComposeScene(
        width = (WIDTH * DENSITY).toInt(),
        height = (HEIGHT * DENSITY).toInt(),
        density = Density(DENSITY),
    ) {
        ArecaThemeProvider(darkTheme = dark, inputMode = InputMode.Touch) {
            Box(Modifier.fillMaxSize().background(ArecaTheme.colors.bgCanvas).padding(16.dp)) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                content(Modifier.fillMaxWidth().focusRequester(focus))
            }
        }
    }.let { scene ->
        try {
            // Frames enough for focus to land and the panel to finish growing in.
            for (frame in 0..150) scene.render(frame * 16_000_000L)
            val data = scene.render(151 * 16_000_000L).encodeToData(EncodedImageFormat.PNG)!!
            OUTPUT.mkdirs()
            File(OUTPUT, "$name${if (dark) "-dark" else ""}.png").writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }
}

/**
 * Renders [SuggestionField]'s panel open — matches under sections with the typed part in bold, the
 * loading line over kept rows, and nothing matching with the row that takes the typed text — to
 * `build/screens`, in both themes.
 *
 * Not an assertion: it fails when a configuration throws during composition or layout, and is how
 * the panel is looked at on a machine with no display.
 */
class SuggestionFieldRenderTest {

    private val matches = listOf(
        SelectOptionSection("recent", "Recent", listOf(brand("Lenovo", "2 items"))),
        SelectOptionSection("brands", "Brands", listOf(brand("Leica"), brand("Lego"), brand("LG"), brand("Miele"))),
    )

    @Test
    fun `renders the open panel`() {
        for (dark in listOf(false, true)) {
            render("suggestion-field-matches", dark) { modifier ->
                FieldGroup(label = "Brand") { field ->
                    SuggestionField(
                        value = "le",
                        onValueChange = {},
                        sections = matches,
                        onSuggestionSelect = {},
                        modifier = modifier,
                        onUseTyped = {},
                        field = field,
                    )
                }
            }
            render("suggestion-field-loading", dark) { modifier ->
                SuggestionField(
                    value = "len",
                    onValueChange = {},
                    sections = matches,
                    onSuggestionSelect = {},
                    modifier = modifier,
                    loading = true,
                )
            }
            render("suggestion-field-no-matches", dark) { modifier ->
                SuggestionField(
                    value = "Zanussi",
                    onValueChange = {},
                    sections = emptyList<SelectOptionSection<String>>(),
                    onSuggestionSelect = {},
                    modifier = modifier,
                    onUseTyped = {},
                    placeholder = { Text("e.g. Bosch") },
                )
            }
        }
    }
}
