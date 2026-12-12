package io.github.youndie.plakat.components

/**
 * Registers Compose's Skiko graphics, which a Compose host registers when it starts. Since Compose 1.13 an
 * `ImageBitmap`, a `Canvas` or a `Paint` made off any host fails on the Skiko targets with "No Compose UI graphics
 * implementation is registered", and a test that draws on a bitmap of its own starts no host.
 */
internal expect fun registerComposeGraphics()
