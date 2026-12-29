package com.jeiel85.toegeun

import com.jeiel85.toegeun.core.Car
import com.jeiel85.toegeun.core.Craft
import com.jeiel85.toegeun.core.Folk
import com.jeiel85.toegeun.core.Goal
import com.jeiel85.toegeun.core.Lost
import com.jeiel85.toegeun.core.Railway
import com.jeiel85.toegeun.core.big
import com.jeiel85.toegeun.core.cost
import com.jeiel85.toegeun.core.span
import com.jeiel85.toegeun.core.whole
import com.jeiel85.toegeun.view.Words
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordsTest {
    @Test fun `money is said the Korean way`() { for ((x, s) in listOf(0.0 to "0", 9.9 to "9", 9870.0 to "9,870", 10_000.0 to "1만", 12_345.0 to "1.23만", 100_500.0 to "10만", 105_000.0 to "10.5만", 99_999_999.0 to "9,999만", 1e8 to "1억", 4.56e9 to "45.6억", 7.89e14 to "789조", 1e16 to "1경")) assertEquals(s, big(x)) }
    @Test fun `a price is never written lower than it is`() { assertEquals("11", cost(10.2)); assertEquals("10", cost(10.0)) }
    @Test fun `very large numbers are still written`() { for (k in 0..300) assertTrue(big(Math.pow(10.0, k.toDouble())).length < 22); assertEquals("∞", big(Double.POSITIVE_INFINITY)) }
    @Test fun `times and whole numbers`() { assertEquals("45초", span(44.2)); assertEquals("3시간 20분", span(12_000.0)); assertEquals("2일 5시간", span(190_800.0)); assertEquals("-1,234,567", whole(-1_234_567)) }
    /** What the rules do is what the words promise. */
    @Test fun `what is written about the numbers is so`() {
        assertEquals(24, Words.items.size); assertEquals(Lost.SHELVES, Words.shelves.size); assertEquals(24, Words.items.toSet().size)
        val r = Railway(1); assertEquals(8 * 3600L, r.patience); r.craft[Craft.NIGHTSHIFT.ordinal] = 1; assertEquals(10 * 3600L, r.patience); assertTrue("10시간" in Words.effect(Craft.NIGHTSHIFT, 0))
        for (f in Folk.entries) { assertTrue(Words.name(f).isNotEmpty() && Words.effect(f).isNotEmpty()); assertTrue(Words.mutter(f).all { it.length <= 16 }) }
        for (c in Car.entries) assertTrue(Words.rule(c).isNotEmpty()); for (g in Goal.entries) assertTrue(Words.goal(g).isNotEmpty())
        val all = (0..11).flatMap { l -> (0..9).map { Words.stop(l, it) } }; assertTrue(all.none { it.isEmpty() })
    }
    /** Every letter that is written is in the fonts, every picture and sound that is asked for is there. */
    @Test fun `the files are there`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "assets/gfx").exists() }
        val gfx = listOf("moon", "clouds", "bellows", "wheel0", "wheel1", "platform", "star", "stamp", "whistle", "i_train", "i_express", "i_craft", "i_lost", "i_shop", "i_gear", "i_sheet", "i_far", "i_ad", "i_bell", "i_ticket") + (0..15).map { "folk$it" } + (0..23).map { "lost$it" } + (0..5).map { "reed$it" } + (0..4).map { "cat$it" } + listOf("", "1", "2", "3").flatMap { listOf("shell$it", "loco$it") } + com.jeiel85.toegeun.view.Scene.INTERIORS + com.jeiel85.toegeun.core.Land.entries.flatMap { l -> com.jeiel85.toegeun.view.Scene.strips(l).flatMap { listOf(it, it + "_l") } }
        val missing = gfx.filter { !File(root, "assets/gfx/$it.png").exists() } + (com.jeiel85.toegeun.view.SOUND_FILES).filter { !File(root, "assets/sound/$it.ogg").exists() }; assertEquals(emptyList<String>(), missing)
    }
}
