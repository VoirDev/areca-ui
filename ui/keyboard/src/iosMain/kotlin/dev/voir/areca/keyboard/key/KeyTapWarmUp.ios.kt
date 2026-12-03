package dev.voir.areca.keyboard.key

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

/** Whether this run has readied the haptics a key's tap plays: once is enough for the process. */
private var isWarmedUp = false

/**
 * Prepares a light impact, the feedback a key plays, the first time a keyboard is shown in this run.
 *
 * Compose plays a key's tap with a feedback generator it never prepares, so the first tap readies
 * the haptics on the spot; run from Xcode, that holds the main thread for about two seconds after the
 * key is pressed. Preparing a generator of the same style once, after the keyboard's first frame,
 * readies them before any key is pressed. Preparing plays nothing, so a silent
 * `LocalHapticFeedback` stays silent.
 */
@Composable
internal actual fun KeyTapWarmUp() {
    LaunchedEffect(Unit) {
        if (isWarmedUp) return@LaunchedEffect
        isWarmedUp = true
        UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).prepare()
    }
}
