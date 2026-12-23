package dev.voir.areca.playground

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.voir.areca.flow.auth.part.LegalConsent
import dev.voir.areca.foundation.feedback.Fallback
import dev.voir.areca.foundation.feedback.FallbackSize
import dev.voir.areca.foundation.layout.BottomActionBar
import dev.voir.areca.foundation.layout.BottomActionBarSize
import dev.voir.areca.foundation.overlay.ConfirmSheet
import dev.voir.areca.foundation.overlay.ConfirmSheetSize
import dev.voir.areca.foundation.status.StatusMark
import dev.voir.areca.foundation.status.StatusMarkState
import dev.voir.areca.foundation.status.StatusScene
import dev.voir.areca.foundation.status.StatusSceneSize
import dev.voir.areca.foundation.text.Text
import dev.voir.areca.foundation.text.TextVariant
import dev.voir.areca.icons.ArecaIcons
import dev.voir.areca.icons.Trash
import dev.voir.areca.modifier.balancedText
import dev.voir.areca.modifier.thenIf
import dev.voir.areca.playground.flow.auth.AuthSamples
import dev.voir.areca.theme.ArecaTheme
import dev.voir.areca.theme.ArecaThemeProvider
import dev.voir.areca.window.InputMode
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/** Logical width of one phone column. */
private const val COLUMN = 375

/** Logical gap between the plain column and the balanced one. */
private const val GAP = 24

/** Time between the frames stepped through before the final one, in nanoseconds. */
private const val FRAME_NANOS = 50_000_000L

/** How long the clock runs before the frame that is kept: past the scene's staged entrance. */
private const val SETTLE_NANOS = 2_000_000_000L

/**
 * Renders the components that balance their texts to `build/screens`, plain and balanced, to be
 * looked at in both themes. It fails only when one of them throws.
 *
 * ```bash
 * ./gradlew :playground:jvmTest --tests '*BalancedTextRenderTest*'
 * ```
 */
@OptIn(ExperimentalComposeUiApi::class)
class BalancedTextRenderTest {

    /** Every component drawn in place: plain on the left, balanced on the right. */
    @Test
    fun `balanced components render`() {
        for (dark in listOf(false, true)) {
            render(name("balanced-components", dark), dark, width = COLUMN * 2 + GAP, height = 860) {
                Row(horizontalArrangement = Arrangement.spacedBy(GAP.dp)) {
                    Components(balanced = false)
                    Components(balanced = true)
                }
            }
        }
    }

    /** The confirm sheet fills its window, so each version is an image of its own. */
    @Test
    fun `balanced confirm sheet renders`() {
        for (dark in listOf(false, true)) {
            for (balanced in listOf(false, true)) {
                val sheet = if (balanced) "balanced-confirm-sheet" else "balanced-confirm-sheet-plain"
                render(name(sheet, dark), dark, width = COLUMN, height = 520) {
                    ConfirmSheet(
                        visible = true,
                        icon = ArecaIcons.Trash,
                        title = "Delete this workspace and everything in it?",
                        description = "Projects, files and comments are removed for all members of it.",
                        confirmText = "Delete workspace",
                        onConfirm = {},
                        onDismiss = {},
                        size = ConfirmSheetSize.default(balanced = balanced),
                    )
                }
            }
        }
    }

    private fun name(base: String, dark: Boolean): String = if (dark) "$base-dark" else base

    private fun render(name: String, dark: Boolean, width: Int, height: Int, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width = width * 2, height = height * 2, density = Density(2f)) {
            ArecaThemeProvider(darkTheme = dark, inputMode = InputMode.Touch) {
                Box(Modifier.fillMaxSize().background(ArecaTheme.colors.bgCanvas)) { content() }
            }
        }
        try {
            // Stepped rather than jumped: an animation started by another begins a frame later.
            for (time in 0L until SETTLE_NANOS step FRAME_NANOS) scene.render(time)
            val data = requireNotNull(scene.render(SETTLE_NANOS).encodeToData(EncodedImageFormat.PNG))
            val output = File(System.getProperty("render.out") ?: "build/screens")
            output.mkdirs()
            File(output, "$name.png").writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }
}

/**
 * One phone-wide column of the components, with real sentences that end in a lone word when plain.
 *
 * @param balanced Whether the components balance their texts.
 */
@Composable
private fun Components(balanced: Boolean) {
    Column(
        modifier = Modifier.width(COLUMN.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ArecaTheme.spacing.lg),
    ) {
        Box(Modifier.height(340.dp)) {
            StatusScene(
                title = "Your import finished with a few warnings",
                mark = { StatusMark(state = StatusMarkState.Success, contentDescription = null) },
                message = "All 3,112 rows were added to your four workspaces today.",
                footnote = "18 rows matched entries you already had and were skipped.",
                stagedEntrance = false,
                size = StatusSceneSize.default(balanced = balanced),
            )
        }
        Fallback(
            title = "No invoices match the filters you have chosen here",
            body = "Clear the filters, or widen the dates to see more of them.",
            actionText = "Clear filters",
            onAction = {},
            size = FallbackSize.default(balanced = balanced),
        )
        LegalConsent(links = AuthSamples.Legal, onLinkClick = {}, balanced = balanced)
        Text(
            text = "Invoices you archive stay here for thirty days before removal.",
            variant = TextVariant.BodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().thenIf(balanced) { balancedText(Alignment.CenterHorizontally) },
        )
        BottomActionBar(
            actionText = "Save",
            onAction = {},
            enabled = false,
            caption = "The file uploads when the import starts, and you can leave this screen",
            hint = "Add a name, a workspace and at least one owner to save this project",
            size = BottomActionBarSize.default(balanced = balanced),
        )
    }
}
