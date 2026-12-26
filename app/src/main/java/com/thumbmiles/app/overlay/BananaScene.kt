package com.thumbmiles.app.overlay

import kotlin.random.Random

/** The ways a banana can interrupt. */
enum class BananaScene {
    /** The peel falls away, but the face stays to ask the question itself. */
    SmilingFruit,

    /** The whole screen is a face, with the question inside its smile. */
    BigGrin,

    /** Three bananas hop in turn, then step aside. */
    Bunch,
}

private var lastScene: BananaScene? = null

/** A random scene, but never the one shown last. */
fun nextScene(): BananaScene = sceneAfter(lastScene, Random).also { lastScene = it }

fun sceneAfter(last: BananaScene?, random: Random): BananaScene =
    BananaScene.entries.filter { it != last }.random(random)
