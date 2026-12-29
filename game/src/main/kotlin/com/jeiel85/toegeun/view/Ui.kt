package com.jeiel85.toegeun.view

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.utils.Align
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Buttons and cards, drawn anew every frame. The screen is `w` wide (10 or more; its height follows), y up; `low` and `high` are its safe lower and upper edge. */
class Ui(val kit: Kit, private val feel: Feel) {
    val cam = OrthographicCamera()
    var w = 10f; private set
    var h = 20f; private set
    var px = 1f; private set
    var low = 0f; private set
    var high = 20f; private set
    private class Spot(val id: String, val x: Float, val y: Float, val w: Float, val h: Float, val again: Boolean, val act: () -> Unit)
    private var spots = ArrayList<Spot>()
    private var before = ArrayList<Spot>()
    private var held = ""; private var holding = 0f; private var repeats = 0
    private val press = HashMap<String, Float>()
    private var dt = 0f
    var t = 0f; private set
    /** Where the buttons are, for tools/play.py: name and middle in parts of the screen, y down. */
    val places get() = spots.joinToString("|") { "${it.id}:%.3f,%.3f".format(java.util.Locale.ROOT, (it.x + it.w / 2) / w, 1 - (it.y + it.h / 2) / h) }

    fun resize(width: Int, height: Int, top: Int, bottom: Int) {
        // (Wide screens get more room at the sides instead of huge buttons.)
        w = max(10f, 17.5f * width / height); h = w * height / width; px = width / w; low = bottom / px; high = h - top / px; cam.setToOrtho(false, w, h)
    }
    fun begin(dt: Float) {
        this.dt = dt; t += dt; before = spots; spots = ArrayList(); cam.update(); kit.batch.projectionMatrix = cam.combined
        // A button that may be held down does its work again and again, faster and faster.
        if (held.isNotEmpty()) { holding += dt; val s = before.lastOrNull { it.id == held }; if (s != null && s.again) while (holding > .38f + repeats * .09f) { repeats++; s.act() } }
    }
    /** What was drawn before cannot be pressed through what comes now. */
    fun cover(color: Color = Ink.DEEP, alpha: Float = .62f) { spots.clear(); if (alpha > 0f) kit.box(0f, 0f, w, h, color, alpha) }

    fun down(x: Float, y: Float): Boolean { held = spots.lastOrNull { hit(it, x, y) }?.id.orEmpty(); holding = 0f; repeats = 0; return held.isNotEmpty() }
    fun up(x: Float, y: Float): Boolean { val s = spots.lastOrNull { it.id == held }; held = ""; if (s != null && hit(s, x, y) && repeats == 0) { feel.sound("button", .5f); feel.knock(8, .25f); s.act(); return true }; return s != null }
    fun let() { held = "" }
    /** Presses a button by its name. */
    fun tap(id: String): Boolean { val s = spots.lastOrNull { it.id == id } ?: return false; s.act(); return true }
    private fun hit(s: Spot, x: Float, y: Float) = x >= s.x - .08f && x <= s.x + s.w + .08f && y >= s.y - .08f && y <= s.y + s.h + .08f
    fun spot(id: String, x: Float, y: Float, w: Float, h: Float, again: Boolean = false, act: () -> Unit): Float {
        spots += Spot(id, x, y, w, h, again, act); val p = press[id] ?: 0f; val q = if (held == id) min(1f, p + dt * 14f) else max(0f, p - dt * 8f); press[id] = q; return q
    }

    /** A button of card. `cx`, `cy` is its middle. */
    fun button(id: String, label: String, cx: Float, cy: Float, wide: Float, tall: Float, color: Color = Ink.RED, ink: Color = Ink.PAPER, small: String = "", icon: String = "", on: Boolean = true, again: Boolean = false, glow: Boolean = false, act: () -> Unit) {
        val p = if (on) spot(id, cx - wide / 2, cy - tall / 2, wide, tall, again, act) else 0f; val k = 1 - p * .04f; val y = cy - p * .05f; val face = if (on) color else Ink.SAND; val dark = if (on) ink else Ink.GREY
        if (glow && on) kit.draw(kit.soft, cx, cy, wide * 1.45f, tall * 2.3f, 0f, Ink.LAMP, .45f + .25f * sin(t * 4.5f))
        kit.card(cx - wide * k / 2, cy - tall / 2 - .08f, wide * k, tall * k, px, Color(face).lerp(Ink.DEEP, .55f), 1f, round = .8f); kit.card(cx - wide * k / 2, y - tall * k / 2, wide * k, tall * k, px, face, 1f, round = .8f)
        val left = if (icon.isNotEmpty()) tall * .60f else 0f; if (icon.isNotEmpty()) fit(icon, cx - wide / 2 + tall * .50f, y, tall * .66f, tall * .66f, alpha = if (on) 1f else .55f)
        val size = tall * if (small.isEmpty()) .42f else .34f
        kit.write(label, cx + left / 2, y + if (small.isEmpty()) 0f else tall * .17f, size, px, dark, within = wide - left - .3f)
        if (small.isNotEmpty()) kit.write(small, cx + left / 2, y - tall * .19f, tall * .30f, px, dark, big = false, within = wide - left - .3f)
    }
    /** Words that can be pressed. */
    fun link(id: String, label: String, cx: Float, cy: Float, size: Float, color: Color = Ink.PAPER, shade: Boolean = false, act: () -> Unit) {
        val wide = label.length * size * .85f + .5f; val p = spot(id, cx - wide / 2, cy - .45f, wide, .9f, false, act); kit.write(label, cx, cy, size * (1 - p * .06f), px, color, big = false, shade = if (shade) Color(Ink.DEEP).also { it.a = .6f } else null)
    }
    /** A round button with a picture on it. */
    fun round(id: String, icon: String, cx: Float, cy: Float, r: Float, color: Color = Ink.PAPER, act: () -> Unit) {
        val p = spot(id, cx - r, cy - r, 2 * r, 2 * r, false, act); val k = 2 * r * (1 - p * .07f); kit.draw(kit.disc, cx, cy - .07f, k, k, 0f, Ink.DEEP, .55f); kit.draw(kit.disc, cx, cy, k, k, 0f, color); fit(icon, cx, cy, k * .62f, k * .62f)
    }
    fun paper(x: Float, y: Float, wide: Float, tall: Float, color: Color = Ink.PAPER, line: Color? = Color(Ink.TEAL).also { it.a = .35f }, alpha: Float = 1f) { kit.card(x + .03f, y - .10f, wide, tall, px, Ink.DEEP, .45f * alpha); kit.card(x, y, wide, tall, px, color, alpha, line) }
    /** A bar that fills from the left. */
    fun bar(x: Float, y: Float, wide: Float, tall: Float, part: Float, color: Color = Ink.LAMP, back: Color = Ink.SAND) { kit.plate(x, y, wide, tall, tall / 2, back); val f = part.coerceIn(0f, 1f) * wide; if (f > tall) kit.plate(x, y, f, tall, tall / 2, color) else if (f > .02f) kit.draw(kit.disc, x + tall / 2, y + tall / 2, tall, tall, 0f, color, f / tall) }
    fun fit(name: String, cx: Float, cy: Float, wide: Float, tall: Float, color: Color = Color.WHITE, alpha: Float = 1f, turn: Float = 0f) { if (!kit.ready(name)) return; val p = kit.picture(name); val k = min(wide / p.regionWidth, tall / p.regionHeight); kit.draw(p, cx, cy, p.regionWidth * k, p.regionHeight * k, turn, color, alpha) }
    fun title(s: String, x: Float, y: Float, size: Float, color: Color = Ink.NIGHT, align: Int = Align.center, alpha: Float = 1f, within: Float = 0f, shade: Color? = null) = kit.write(s, x, y, size, px, color, align, true, alpha, shade, within)
    fun words(s: String, x: Float, y: Float, size: Float, color: Color = Ink.NIGHT, align: Int = Align.center, alpha: Float = 1f, within: Float = 0f, shade: Color? = null) = kit.write(s, x, y, size, px, color, align, false, alpha, shade, within)
    /** The words in lines no wider than `within`, broken between words. */
    fun lines(s: String, size: Float, within: Float): List<String> { val out = ArrayList<String>(); var now = ""; for (p in s.split(" ")) { val more = if (now.isEmpty()) p else "$now $p"; if (now.isNotEmpty() && kit.width(more, size, px) > within) { out += now; now = p } else now = more }; out += now; return out }
    /** Writes words over several lines, the first at `y`. Gives the place below the last. */
    fun text(s: String, x: Float, y: Float, size: Float, within: Float, color: Color = Ink.NIGHT, align: Int = Align.center, alpha: Float = 1f): Float { var at = y; for (l in lines(s, size, within)) { words(l, x, at, size, color, align, alpha); at -= size * 1.42f }; return at }
    /** An amount of stars with its sign, its left edge at `x`. */
    fun stars(n: String, x: Float, y: Float, size: Float, color: Color = Ink.NIGHT, shade: Color? = null) { fit("star", x + size * .5f, y, size * 1.05f, size * 1.05f); title(n, x + size * 1.15f, y, size * .85f, color, Align.left, shade = shade) }
}
