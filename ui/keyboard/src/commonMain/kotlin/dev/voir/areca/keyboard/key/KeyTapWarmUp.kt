package dev.voir.areca.keyboard.key

import androidx.compose.runtime.Composable

/**
 * Readies the platform for a key's tap feedback while a keyboard is shown, so the first press plays
 * it without delay. Where the platform needs nothing readied, it does nothing.
 */
@Composable
internal expect fun KeyTapWarmUp()
