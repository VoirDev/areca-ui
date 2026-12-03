package dev.voir.areca.keyboard.key

import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * A virtual key's light tap: Compose on iOS plays nothing for
 * [HapticFeedbackType.KeyboardTap], and a light impact for this.
 */
internal actual val KeyTapHaptic: HapticFeedbackType = HapticFeedbackType.VirtualKey
