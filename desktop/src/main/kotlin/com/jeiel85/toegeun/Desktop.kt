package com.jeiel85.toegeun

import com.badlogic.gdx.ApplicationListener
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.jeiel85.toegeun.core.Car
import com.jeiel85.toegeun.view.Bare
import com.jeiel85.toegeun.view.Game
import com.jeiel85.toegeun.view.Over
import com.jeiel85.toegeun.view.Place
import java.util.zip.Deflater

private val SIZE = (System.getenv("SIZE") ?: "540x1200").split("x").map { it.toInt() }
/** A Tuesday in December 2026, at midnight where the player is. */
private const val DAY = 1_797_865_200L

/** A railway for pictures: so many carriages of about such levels, on such a line and station. */
internal fun sample(cars: Int, level: Int, line: Int = 0, station: Int = 2, at: Long, more: String = ""): String {
    val levels = Car.entries.indices.joinToString(",") { if (it < cars) "${(level - it * level / 14).coerceAtLeast(1)}" else "0" }
    val zero = { n: Int -> List(n) { "0" }.joinToString(",") }
    val m = linkedMapOf("v" to "1", "money" to "1.0E${2 + cars}", "stars" to "145", "stamps" to "6", "level" to levels, "train" to Car.entries.take(cars).joinToString(",") { it.name }, "engine" to "${station * 3 + 4}", "line" to "$line", "station" to "$station", "way" to "20", "aboard" to "1,1,1,0,1,1,1,1,0,0,0,0,0,0,0,0", "doors" to "0", "choice" to "", "craft" to "2,1,0,1,0,1,0,0", "found" to "1,1,1,1,2,1,0,1,1,0,0,1,0,0,1,1,0,1,0,0,0,0,1,0", "tally" to "60,12,14,3,4,1,300,5", "done" to "1,1,1,1,1,1,1,1,1,1,1,1," + zero(32), "most" to "$cars", "top" to "$level", "rest" to "0", "boost" to "0", "express" to "", "back" to "0", "day" to "${(at + 32400) / 86400}", "ads" to "1", "visit" to "3", "greeted" to "true", "last" to "$at", "earned" to "1000", "pilots" to "true", "coat" to "0", "coats" to "1,0,0,0", "given" to "")
    for (p in more.split(";")) if ('=' in p) m[p.substringBefore('=')] = p.substringAfter('='); return m.entries.joinToString("\n") { "${it.key}=${it.value}" }
}

/**
 * No words: the game in a window. "shots <folder> <what,what,...>": pictures of what is asked for, without a window, 540x1200 each (or as large as SIZE=1080x2400 in the environment says).
 * "monkey <seed> <minutes>": everything is pressed at random, to see whether something breaks (Monkey.kt).
 */
fun main(args: Array<String>) {
    val config = Lwjgl3ApplicationConfiguration(); config.setTitle("퇴근열차")
    if (args.isEmpty()) { config.setWindowedMode(486, 1080); config.setForegroundFPS(60); Lwjgl3Application(Game(Bare("desktop", false)), config); return }
    if (args[0] == "monkey") { monkey(args[1].toInt(), args[2].toFloat(), SIZE[0], SIZE[1], config); return }
    config.setInitialVisible(false); config.setWindowedMode(270, 600); config.disableAudio(true)
    val host = Bare("0.1.0"); host.clock = DAY + 21 * 3600; val game = Game(host).also { it.tick = 1f / 30; it.wide = SIZE[0]; it.tall = SIZE[1] }; val out = args[1]
    Lwjgl3Application(object : ApplicationListener by game {
        override fun render() {
            val buffer = FrameBuffer(Pixmap.Format.RGBA8888, SIZE[0], SIZE[1], false); var n = 0
            fun wait(s: Float) { var t = 0f; buffer.begin(); while (t < s) { game.render(); t += game.tick }; buffer.end() }
            fun shot(name: String, after: Float = 1f) { wait(after); buffer.begin(); val p = Pixmap.createFromFrameBuffer(0, 0, SIZE[0], SIZE[1]); buffer.end(); PixmapIO.writePNG(FileHandle("$out/%02d-$name.png".format(n++)), p, Deflater.BEST_SPEED, true); p.dispose() }
            /** A railway at an hour of the day. */
            fun set(h: Float, s: (Long) -> String) { host.clock = DAY + (h * 3600).toLong(); game.go(Place.PLAY); game.load(s(host.clock)); game.show(Over.NONE) }
            wait(3f)
            for (what in args[2].split(",")) when (what) {
                "title" -> { game.load(sample(5, 60, at = host.now)); game.go(Place.TITLE); shot(what, 2f) }
                "first" -> { set(20f) { com.jeiel85.toegeun.core.Railway(1).write() }; shot("first0", 1.5f); repeat(3) { game.scene.toScreen(game.scene.x(0), 3f).let { (x, y) -> val i = Gdx.input.inputProcessor; val px = (x / game.ui.w * Gdx.graphics.width).toInt(); val py = ((1 - y / game.ui.h) * Gdx.graphics.height).toInt(); i.touchDown(px, py, 0, 0); wait(.05f); i.touchUp(px, py, 0, 0) }; wait(.2f) }; shot("first1", .1f); wait(8f); game.ui.tap("개조"); shot("first2", .2f) }
                "stand" -> { set(21.5f) { sample(7, 110, station = 1, at = it, more = "aboard=1,1,0,0,1,1,0,0,1,0,0,1,0,0,0,1") }; game.aim(1); shot(what, 4.2f) }
                "snow" -> { set(20f) { sample(9, 110, station = 6, at = it, more = "aboard=0,1,1,1,0,0,1,0,0,1,1,0,1,0,1,0") }; game.aim(5); shot(what, 3.4f) }
                "lost" -> { set(20f) { sample(7, 60, station = 4, at = it, more = "found=1,1,1,1,2,1,1,1,1,1,0,1,1,0,1,1,1,1,0,1,1,0,1,0") }; game.show(Over.LOST); shot(what, .8f) }
                "wide" -> { set(21f) { sample(9, 110, station = 0, at = it, more = "aboard=1,1,1,1,1,1,1,1,0,0,0,0,0,0,0,0") }; wait(.2f); game.ui.tap("풍경"); shot(what, 7f) }
                "night" -> { set(21f) { sample(6, 60, at = it) }; game.ui.tap("닫기"); shot(what, 1.5f) }
                "day" -> { set(11f) { sample(6, 60, station = 3, at = it) }; shot(what, 1.5f) }
                "dusk" -> { set(18.2f) { sample(8, 60, station = 2, at = it) }; repeat(2) { game.ui.tap("뒤로") }; shot(what, 1.5f) }
                "dawn" -> { set(6.6f) { sample(4, 30, station = 1, at = it) }; shot(what, 1.5f) }
                "engine" -> { set(20f) { sample(3, 30, at = it) }; game.aim(-1); shot(what, 1.5f) }
                "whole" -> { set(21f) { sample(9, 120, station = 3, at = it) }; wait(.2f); game.ui.tap("풍경"); shot(what, 2.5f) }
                "choice" -> { set(20f) { sample(4, 30, at = it, more = "doors=1;choice=CAT,PENGUIN,FOX") }; shot(what, 4f) }
                "terminus" -> { set(20f) { sample(8, 90, station = 10, at = it) }; shot(what) }
                "desk" -> { set(11f) { sample(7, 60, at = it) }; game.go(Place.DESK); shot(what) }
                "star" -> { set(21f) { sample(6, 110, at = it) }; wait(.5f); game.scene.drop(); shot(what, 1.4f) }
                "tap" -> { set(21f) { sample(6, 110, at = it) }; wait(1f); repeat(3) { game.ui.tap("개조"); wait(.07f) }; shot(what, .1f) }
                "taps" -> { set(14.5f) { sample(3, 20, at = it) }; wait(.5f); repeat(9) { game.scene.tapped(0, if (it % 3 == 0) 1.0 else 12345.0, 4.5f + it % 2 * .2f, 9f); wait(.09f) }; shot(what, .02f) }
                "lands" -> for (l in 0..5) { set(listOf(21f, 18f, 9f, 20f, 15f, 22f)[l]) { sample(5, 60, station = l * 2, at = it) }; shot("land$l", 3.2f) }
                "salt" -> { set(21f) { sample(10, 100, line = 1, station = 8, at = it) }; shot(what, 2f) }
                "cat" -> { set(20f) { sample(12, 100, station = 6, at = it) }; game.aim(9); shot(what, 3f) }
                "cars" -> for (c in 0..11) { set(21f) { sample(12, 100, station = 2, at = it) }; game.aim(c); shot("car$c", 1.2f) }
                "pages" -> for (o in Over.entries) { if (o == Over.NONE || o == Over.BACK || o == Over.BOXES) continue; set(20f) { sample(6, 60, station = if (o == Over.TERMINUS) 10 else 3, at = it, more = "greeted=${o != Over.GREET}") }; wait(.2f); game.show(o); shot(o.name.lowercase(), .6f) }
                "boxes" -> { set(20f) { sample(6, 60, at = it, more = "express=SHIFT;back=5") }; game.show(Over.EXPRESS); shot("arrived", .5f); game.ui.tap("상자 열기"); shot(what, 4f) }
                "back" -> { set(20f) { sample(6, 60, at = it, more = "last=${it - 12000}") }; game.resume(); shot(what, 1.5f) }
                else -> error(what)
            }
            println("$n pictures"); buffer.dispose(); Gdx.app.exit()
        }
    }, config)
}
