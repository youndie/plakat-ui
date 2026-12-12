package io.github.youndie.plakat.components

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.registerSkikoComposeImplementation

// The registration a Compose host makes; registering the same implementation again is a no-op.
@OptIn(InternalComposeUiApi::class)
internal actual fun registerComposeGraphics() = registerSkikoComposeImplementation()
