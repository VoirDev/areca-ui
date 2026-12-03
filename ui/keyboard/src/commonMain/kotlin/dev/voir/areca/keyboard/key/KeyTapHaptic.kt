package dev.voir.areca.keyboard.key

import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * The feedback a key press asks [androidx.compose.ui.hapticfeedback.HapticFeedback] for: the
 * platform's own keyboard tap where Compose plays one, else the light tap it plays for a virtual key.
 */
internal expect val KeyTapHaptic: HapticFeedbackType
