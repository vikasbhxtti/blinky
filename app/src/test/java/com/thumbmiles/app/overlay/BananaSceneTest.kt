package com.thumbmiles.app.overlay

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BananaSceneTest {
    @Test
    fun `never shows the same scene twice running, and gets to them all`() {
        val random = Random(1)
        val shown = generateSequence(sceneAfter(null, random)) { sceneAfter(it, random) }.take(200).toList()
        for ((a, b) in shown.zipWithNext()) assertNotEquals(a, b)
        assertEquals(BananaScene.entries.toSet(), shown.toSet())
    }

    @Test
    fun `any scene can come first`() {
        val first = (1..100).map { sceneAfter(null, Random(it)) }.toSet()
        assertEquals(BananaScene.entries.toSet(), first)
    }
}
