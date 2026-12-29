package com.jeiel85.toegeun.view

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.glutils.ShaderProgram
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.BufferUtils
import com.badlogic.gdx.utils.Disposable
import com.jeiel85.toegeun.core.Car
import com.jeiel85.toegeun.core.Folk
import com.jeiel85.toegeun.core.Land
import com.jeiel85.toegeun.core.Railway
import com.jeiel85.toegeun.core.Rules
import com.jeiel85.toegeun.core.big
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** A picture that is drawn onto, as large as the screen or a part of it. Its colours are multiplied by how much they cover. */
private class Canvas(private val part: Float) : Disposable {
    private var buffer: FrameBuffer? = null
    private val was = BufferUtils.newIntBuffer(16); private val port = BufferUtils.newIntBuffer(16)
    val texture: Texture get() = buffer!!.colorBufferTexture
    fun on(draw: () -> Unit) {
        Gdx.gl.glGetIntegerv(GL20.GL_FRAMEBUFFER_BINDING, was); Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, port)
        val w = max(16, (port[2] * part).toInt()); val h = max(16, (port[3] * part).toInt())
        val to = buffer?.takeIf { it.width == w && it.height == h } ?: run { buffer?.dispose(); FrameBuffer(Pixmap.Format.RGBA8888, w, h, false).also { it.colorBufferTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); buffer = it } }
        to.bind(); Gdx.gl.glViewport(0, 0, w, h); Gdx.gl.glClearColor(0f, 0f, 0f, 0f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); draw()
        Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, was[0]); Gdx.gl.glViewport(port[0], port[1], port[2], port[3])
    }
    override fun dispose() { buffer?.dispose() }
}

/** The light of an hour of the day. */
private class Light(val top: Color, val low: Color, val tint: Color, val deep: Color, val night: Float)
private fun light(h: Float): Light {
    fun l(top: String, low: String, tint: String, deep: String, night: Float) = Light(Color.valueOf(top), Color.valueOf(low), Color.valueOf(tint), Color.valueOf(deep), night)
    val night = l("0F1A33", "4A7D93", "A3B4CA", "1B3A52", 1f); val dawn = l("35607A", "F0C8A0", "E2CDBE", "3C6272", .35f); val day = l("6FA2AC", "F1E6CE", "FFFFFF", "4E8088", 0f); val low = l("5B8794", "F5D9A8", "FFF1DA", "46727C", .1f)
    val dusk = l("2B4867", "F0A35C", "F0C6A4", "2C4C60", .45f); val blue = l("16274A", "5C8697", "94A8BF", "1D3A50", .85f)
    val keys = listOf(0f to night, 5f to night, 6.4f to dawn, 8.5f to day, 15f to day, 16.8f to low, 18.3f to dusk, 19.6f to blue, 21.5f to night, 24f to night)
    val k = keys.indexOfLast { it.first <= h }.coerceIn(0, keys.size - 2); val (a, x) = keys[k]; val (b, y) = keys[k + 1]; val f = ((h - a) / (b - a)).coerceIn(0f, 1f)
    fun m(p: Color, q: Color) = p.cpy().lerp(q, f)
    return Light(m(x.top, y.top), m(x.low, y.low), m(x.tint, y.tint), m(x.deep, y.deep), MathUtils.lerp(x.night, y.night, f))
}

/**
 * What is seen of the railway: the sky of the hour, the land going by, the water, and the train with everybody in it. It only shows; what is so is asked of `Railway`.
 * Along the train, places are in units with the middle of the engine at 0 and the carriages behind it to the right, the rails at 0 and y up. The screen is `Ui`'s: 10 units wide or more.
 */
class Scene(private val kit: Kit, private val feel: Feel) : Disposable {
    companion object {
        const val STEP = 7.75f          // from one carriage to the next
        const val WIDE = 7.4f           // a carriage,
        const val TALL = 6.46f          // its body without the wheels,
        const val FOOT = .52f           // and how high that stands above the rails
        // The opening of a carriage in parts of its body, from the left and from below (tools/art.py prints them).
        const val LEFT = .087f; const val RIGHT = .913f; const val LOW = .228f; const val HIGH = .813f
        /** The far shore lies so high above the rails that the roofs just reach it: the whole lake is seen behind the train. */
        const val SHORE = 5.35f
        const val ENGINE = 12.6f
        val INTERIORS = Car.entries.map { "car_${it.name.lowercase()}" }
        fun strips(l: Land) = listOf("far_${l.name.lowercase()}", "near_${l.name.lowercase()}")
    }
    private class Fly(val s: String, var x: Float, var y: Float, val high: Float, val color: Color, val life: Float, val fare: Boolean = false) { var age = 0f }
    private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, val size: Float, val life: Float, val color: Color, val glow: Boolean) { var age = 0f; var turn = 0f }
    private class Mote(var x: Float, var y: Float, val z: Float, var turn: Float)

    private val water = ShaderProgram(kit.batch.shader.vertexShaderSource, Gdx.files.internal("shaders/water.frag").readString()).also { check(it.isCompiled) { it.log } }
    private val land = Canvas(.5f); private val train = Canvas(1f)
    private val cam = OrthographicCamera()
    private val rng = Random(7)
    private val flies = ArrayList<Fly>(); private val bits = ArrayList<Bit>(); private val motes = List(46) { Mote(rng.nextFloat(), rng.nextFloat(), .35f + rng.nextFloat() * .65f, rng.nextFloat() * 360) }
    private val sky = List(70) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()) }
    private var w = 10f; private var h = 22f; private var px = 108f
    /** Where the rails are on the screen, and up to where the sky is seen. */
    var rail = 8.2f
    /** Where on the train the eye is, and where it goes; how near it is, and how near it wants to be. */
    var eye = 0f; var goal = 0f; var near = .72f; var wish = .72f
    private var t = 0f
    /** How far the land has gone by. */
    private var far = 0f
    private var pace = 0f
    /** 0 while the train runs, 1 while it stands at a platform. */
    var stood = 0f; private set
    private var leaving = 0f
    private var stopping = false
    private var hour = 12f
    private var now = Land.CITY; private var before: Land? = null; private var fade = 1f
    private var swell = 0f
    /** A star falling through the sky: where it is (parts of the way), and where it was caught. */
    var star = -1f; private set
    private var starY = 0f
    private var talk: Triple<Int, String, Float>? = null; private var quiet = 6f
    private val beat = FloatArray(Car.entries.size) { it * .37f }
    private val jolt = FloatArray(Car.entries.size + 1)
    /** The last carriage rolls up to the others when it is new: how far it still is. */
    private var coming = 0f
    private var lit: Light = light(12f)

    fun resize(w: Float, h: Float, px: Float) { this.w = w; this.h = h; this.px = px }
    fun x(car: Int) = (car + 1) * STEP + (ENGINE - WIDE) / 2
    /** Where something on the train is on the screen. */
    fun toScreen(x: Float, y: Float) = (w / 2 + (x - eye) * near) to (rail + y * near)
    /** What of the train is under a finger: -1 the engine, 0 and up the carriages, null nothing. */
    fun at(sx: Float, sy: Float, cars: Int): Int? { val y = (sy - rail) / near; if (y < 0 || y > TALL + 1.1f) return null; val at = eye + (sx - w / 2) / near; return (-1 until cars).firstOrNull { abs(at - if (it < 0) 0f else x(it)) < (if (it < 0) ENGINE else WIDE) / 2 } }
    fun nearest(cars: Int) = (-1 until cars).minBy { abs(eye - if (it < 0) 0f else x(it)) }
    fun starAt() = star.takeIf { it >= 0 }?.let { (w * (1.1f - 1.25f * it)) to (h * (.78f - .13f * it) + starY) }
    fun caught() { starAt()?.let { (x, y) -> burst(x, y, 26, 6f, Ink.LAMP) }; star = -1f }
    /** Two carriages changed places: both settle with a jolt. */
    fun swapped(a: Int, b: Int) { jolt[a + 1] = 1f; jolt[b + 1] = 1f }
    fun drop() { if (star < 0) { star = 0f; starY = (rng.nextFloat() - .5f) * 1.2f; feel.sound("wish", .5f) } }

    // ---- what has just happened
    /** However fast somebody taps, each fare can be read: a new one pushes those before it up, and the fifth is gone. */
    fun tapped(car: Int, much: Double, sx: Float, sy: Float) {
        jolt[car + 1] = 1f; var top = sy + .5f; var n = 0
        for (k in flies.indices.reversed()) { val f = flies[k]; if (!f.fare || abs(f.x - sx) > 1.8f) continue; if (++n > 4) { flies.removeAt(k); continue }; f.y = f.y.coerceAtLeast(top + .5f); top = f.y }
        flies += Fly("+${big(much)}", sx, sy + .5f, .42f, Ink.PAPER, .8f, true); burst(sx, sy, 5, 3f, Ink.LAMP)
    }
    fun burst(x: Float, y: Float, n: Int, force: Float, color: Color, glow: Boolean = true) = repeat(n) { val a = rng.nextFloat() * 360; val v = force * (.3f + rng.nextFloat()); if (bits.size < 260) bits += Bit(x, y, MathUtils.cosDeg(a) * v, MathUtils.sinDeg(a) * v + force * .4f, .10f + rng.nextFloat() * .16f, .5f + rng.nextFloat() * .6f, color, glow) }
    fun built(car: Int, doubled: Boolean) { jolt[car + 1] = 1f; val (sx, sy) = toScreen(if (car < 0) 0f else x(car), TALL * .55f); if (doubled) { swell = 1f; repeat(5) { burst(sx + (it - 2) * near * 1.3f, sy + near * 1.6f, 9, 5f, if (it % 2 == 0) Ink.LAMP else Ink.CREAM) }; flies += Fly("두 배!", sx, sy + near * 3.4f, .9f, Ink.LAMP, 1.5f) } else burst(sx, sy - near * 2f, 7, 3f, Ink.LAMP) }
    /** Another railway: nothing of the one before is left standing about. */
    fun reset() { stood = 0f; leaving = 0f; stopping = false; star = -1f; talk = null; coming = 0f; flies.clear(); bits.clear() }
    fun coupled() { coming = 9f }
    fun say(s: String, x: Float, y: Float, high: Float = .5f, color: Color = Ink.PAPER, life: Float = 1.3f) { flies += Fly(s, x, y, high, color, life) }
/** Along the whole train and back again, slowly, for one who only looks. */
    fun stroll(r: Railway, t: Float) { val from = w / 2 / near - ENGINE / 2 - .3f; val to = max(from, x(r.train.size - 1) + WIDE / 2 + .3f - w / 2 / near); val long = max(8f, (to - from) / 2.2f); goal = from + (to - from) * (.5f - .5f * MathUtils.cos(t / long * MathUtils.PI)) }

    /** Time goes by. `hour`: of the day, with its parts. `halt`: whether the train should stand at a platform. */
    fun step(dt: Float, r: Railway, hour: Float, halt: Boolean, still: Boolean) {
        t += dt; this.hour = hour; lit = light(hour)
        if (r.land != now) { before?.let(::forget); before = now; now = r.land; fade = 0f }
        if (fade < 1f) { fade = min(1f, fade + dt / 2.5f); if (fade >= 1f) { before?.let(::forget); before = null } }
        val run = (if (r.hornLeft > 0) 9f else 4.4f + min(2f, r.engine * .05f))
        if (halt && !stopping && leaving == 0f) stopping = true else if (!halt && stopping) { stopping = false; if (stood > .02f) leaving = .001f else stood = 0f }
        if (stopping) stood = min(1f, stood + dt / 2.6f) else if (leaving > 0f) { leaving = min(1f, leaving + dt / 2.4f); if (leaving >= 1f) { leaving = 0f; stood = 0f } }
        pace += ((if (stood > 0f) 0f else run) - pace) * min(1f, dt * 1.6f)
        val v = if (stopping) run * (1 - stood) * (1 - stood) else if (leaving > 0f) run * leaving else pace; far += v * dt; speed = v
        near += (wish - near) * (1 - exp(-7f * dt)); eye += (goal - eye) * (1 - exp(-8f * dt)); swell = max(0f, swell - dt * 1.6f); coming = max(0f, coming - dt * (3f + coming * 2.2f))
        for (i in jolt.indices) jolt[i] = max(0f, jolt[i] - dt * 4.5f)
        if (star >= 0f) { star += dt / 3.4f; if (star > 1f) star = -1f }
        flies.removeAll { it.age += dt; it.y += dt * 1.1f * (1 - it.age / it.life * .7f); it.age >= it.life }
        bits.removeAll { it.age += dt; it.vy -= 7f * dt; it.x += it.vx * dt; it.y += it.vy * dt; it.age >= it.life }
        val fall = when (now) { Land.SNOW -> .9f; Land.BLOSSOM -> .6f; Land.CITY -> 0f; else -> -.05f }
        for (m in motes) { m.x += (v * .05f * m.z + .02f) * dt; m.y -= fall * .11f * m.z * dt - sin(t * .7f + m.turn) * .008f * dt; m.turn += 40 * dt * m.z; if (m.x > 1.05f) { m.x = -.05f; m.y = rng.nextFloat() }; if (m.y < 0f) { m.y = 1.02f; m.x = rng.nextFloat() } }
        // What each carriage earns rises from its roof now and then.
        if (!still && near > .5f) { val f = r.fares(hour.toInt()); for (i in r.train.indices) { val c = r.train[i].ordinal; beat[c] += dt / 2.6f; if (beat[c] >= 1f) { beat[c] -= 1f; val (sx, sy) = toScreen(x(i), TALL + FOOT); if (sx in 0f..w) flies += Fly("+${big(f[i] * r.times * 2.6)}", sx, sy + .15f, .34f, Ink.LAMP, 1.5f) } } }
        // And somebody mutters.
        talk = talk?.let { (who, s, left) -> if (left - dt > 0) Triple(who, s, left - dt) else null }
        if (talk == null && !still) { quiet -= dt; if (quiet < 0) { quiet = 9f + rng.nextFloat() * 8; val seen = seats(r).filter { (_, x, _) -> toScreen(x, 0f).first in 1.6f..w - 1.6f }; if (seen.isNotEmpty() && near > .5f) { val (f, _, k) = seen.random(rng); talk = Triple(k, Words.mutter(f).random(rng), 3.6f) } } }
    }
    private var speed = 0f
    private fun forget(l: Land) { if (l != now) for (n in strips(l)) { kit.drop(n); kit.drop(n + "_l") } }

    /** Who sits where: the kind, the place along the train, and a number that stays the same. */
    private fun seats(r: Railway): List<Triple<Folk, Float, Int>> {
        val n = r.train.size; val out = ArrayList<Triple<Folk, Float, Int>>(); var k = 0
        for (f in Folk.entries) for (j in 0 until min(3, r.of(f))) { val c = (k * 5 + f.ordinal) % n; val slot = floatArrayOf(-1.75f, 1.65f, 0f)[out.count { abs(it.second - x(c)) < STEP / 2 } % 3]; out += Triple(f, x(c) + slot, k); k++ }
        return out
    }

    // ---- drawing
    private fun quad(p: TextureRegion, x: Float, y: Float, w: Float, h: Float, low: Color, high: Color) {
        val a = low.toFloatBits(); val b = high.toFloatBits()
        kit.batch.draw(p.texture, floatArrayOf(x, y, a, p.u, p.v2, x, y + h, b, p.u, p.v, x + w, y + h, b, p.u2, p.v, x + w, y, a, p.u2, p.v2), 0, 20)
    }
    private fun add() = kit.batch.setBlendFunctionSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE, GL20.GL_ZERO, GL20.GL_ONE)
    private fun over() = kit.batch.setBlendFunctionSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA)
    private fun glow(x: Float, y: Float, size: Float, color: Color, a: Float) = kit.draw(kit.soft, x, y, size, size, 0f, color, a)

    private val shore get() = rail + SHORE * (near / Hud.NEAR).coerceIn(.62f, 1.05f)

    /** Sky and land. */
    private fun outside() {
        val b = kit.batch; val top = h * 1.02f
        quad(kit.dot, 0f, shore, w, top - shore, lit.low, lit.top.cpy().lerp(lit.low, .02f))
        // The upper part darker, so that the pale band keeps to the horizon.
        quad(kit.dot, 0f, shore + (top - shore) * .42f, w, (top - shore) * .58f, Color(lit.top.r, lit.top.g, lit.top.b, 0f), lit.top)
        if (lit.night > .3f) for ((i, s) in sky.withIndex()) { val a = (lit.night - .3f) * (.35f + .65f * s.third) * (.75f + .25f * sin(t * (.6f + s.third) + i)) * if (now == Land.SALT) 1.3f else 1f; val z = if (s.third > .93f) .085f else .045f; kit.draw(kit.disc, s.first * w, shore + 1.5f + s.second * (top - shore - 1.5f), z, z, 0f, Ink.CREAM, a.coerceIn(0f, 1f)) }
        // The moon goes over by night, the sun by day.
        val isNight = hour < 6f || hour > 18.6f; val way = if (isNight) ((hour + 5.4f) % 24) / 11.4f else (hour - 6f) / 12.6f; val mx = w * (1.02f - way * 1.04f).coerceIn(-.1f, 1.1f); val my = shore + (top - shore) * (.34f + .22f * sin(way * MathUtils.PI))
        if (isNight) { add(); glow(mx, my, 4.4f, Ink.MIST, .22f); over(); if (kit.ready("moon")) kit.draw(kit.picture("moon"), mx, my, 1.05f, 1.05f * kit.picture("moon").regionHeight / kit.picture("moon").regionWidth) }
        else { add(); glow(mx, my, 6f, Ink.LAMP, .30f); over(); kit.draw(kit.disc, mx, my, 1.05f, 1.05f, 0f, Color.valueOf("FFF2D2"), .95f) }
        if (kit.ready("clouds")) { val p = kit.picture("clouds"); val cw = 13f; val ch = cw * p.regionHeight / p.regionWidth; for (k in 0..1) { val y = shore + (top - shore) * (.36f + .34f * k) - ch / 2; val s = floorMod(far * (.006f + .004f * k) + t * .02f * (k + 1) + k * 5f, cw * 2); var x = s - cw * 2; var i = 0; while (x < w) { b.color = Color(lit.low).lerp(Ink.CREAM, .3f).also { it.a = .34f - .1f * k }; b.draw(p.texture, if (i % 2 == 0) x else x + cw, y, if (i % 2 == 0) cw else -cw, ch, p.u, p.v2, p.u2, p.v); x += cw; i++ } } }
        before?.let { distant(it, 1f) }; distant(now, if (before != null) fade else 1f)
    }
    private fun strip(name: String, wide: Float, base: Float, slip: Float, tint: Color, a: Float, flip: Boolean = false) {
        if (!kit.ready(name)) return
        val p = kit.picture(name); val sh = wide * p.regionHeight / p.regionWidth * if (flip) -.8f else 1f; val lamps = lit.night > .1f && kit.ready(name + "_l")
        var x = floorMod(far * slip, wide) - wide
        while (x < w) { kit.batch.setColor(tint.r, tint.g, tint.b, a); kit.batch.draw(p, x, base, wide, sh); if (lamps) { add(); kit.batch.setColor(1f, 1f, 1f, a * lit.night * .9f); kit.batch.draw(kit.picture(name + "_l"), x, base, wide, sh); over() }; x += wide }
    }
    private fun distant(l: Land, a: Float) {
        strip(strips(l)[0], 15f, shore - .03f, .035f, lit.tint.cpy().lerp(lit.low, .26f), a)
        // Mist lies on the water in front of the far land.
        quad(kit.dot, 0f, shore, w, 1.1f, Color(lit.low.r, lit.low.g, lit.low.b, .42f * a), Color(lit.low.r, lit.low.g, lit.low.b, 0f))
    }
    /** The bank on this side of the lake, right behind the train, and its image in the water. */
    private fun bank(l: Land, a: Float) { val base = rail + 1.15f; val tint = lit.tint.cpy().lerp(lit.low, .06f); strip(strips(l)[1], 15.5f, base, .16f, tint.cpy().lerp(lit.deep, .45f), a * .55f, true); strip(strips(l)[1], 15.5f, base, .16f, tint, a) }
    private fun floorMod(a: Float, b: Float) = a - floor(a / b) * b

    private fun wheels(cx: Float, spread: Float, list: FloatArray, big: Boolean) {
        val p = kit.picture(if (big) "wheel0" else "wheel1"); val d = if (big) 1.5f else 1.22f
        for (o in list) kit.draw(p, cx + o * spread, d / 2 + .02f, d, d, far / (d / 2) * MathUtils.radiansToDegrees % 360, lit.tint.cpy().lerp(Color.WHITE, .15f))
    }

    /** The train, in its own places. */
    private fun rolling(r: Railway) {
        val b = kit.batch; val body = lit.tint.cpy().lerp(Color.WHITE, .22f); val inside = lit.tint.cpy().lerp(Color.WHITE, .80f); val suffix = if (r.coat == 0) "" else "${r.coat}"
        fun shake(i: Int) = (sin(far * 1.9f + i * 1.7f) * .022f + sin(far * 4.7f + i) * .010f) * min(1f, speed / 3f)
        val half = w / 2 / near + WIDE; fun seen(x: Float) = abs(x - eye) < half
        // Couplings and bellows first: the bodies cover their ends.
        for (i in r.train.indices) { val x = x(i) - STEP / 2 - (if (i == 0) .1f else 0f) + (if (i == r.train.size - 1) coming / 2 else 0f); if (seen(x) && kit.ready("bellows")) kit.draw(kit.picture("bellows"), x, FOOT + TALL * .45f, 1.0f, TALL * .62f, 0f, body) }
        val folk = seats(r)
        for (i in r.train.indices) {
            val c = r.train[i]; val x = x(i) + if (i == r.train.size - 1) coming else 0f; if (!seen(x)) continue
            val j = jolt[i + 1]; val y = FOOT + shake(i) + j * j * .10f; val lx = x - WIDE / 2 + WIDE * LEFT; val ow = WIDE * (RIGHT - LEFT); val ly = y + TALL * LOW; val oh = TALL * (HIGH - LOW)
            val name = INTERIORS[c.ordinal]; val lamp = .97f + .03f * sin(t * 7.3f + i * 2) * sin(t * 3.1f + i)
            if (kit.ready(name)) { b.setColor(inside.r * lamp, inside.g * lamp, inside.b * lamp, 1f); b.draw(kit.picture(name), lx - .06f, ly - .06f, ow + .12f, oh + .12f) } else kit.box(lx, ly, ow, oh, Ink.RUST)
            if (c == Car.CATS) cats(x, ly, inside)
            for ((f, fx, k) in folk) if (abs(fx - x(i)) < STEP / 2) person(f, fx + (x - x(i)), ly + .05f, k, inside)
            if (c == Car.BATH || c == Car.SNACK) for (k in 0..3) { val q = (t * .22f + k * .25f) % 1f; kit.draw(kit.soft, x + (k - 1.5f) * 1.1f + sin(t + k) * .2f, ly + oh * (.35f + q * .55f), 1.5f + q, 1.3f + q, 0f, Ink.CREAM, .30f * sin(q * MathUtils.PI)) }
            add(); glow(x, ly + oh * .62f, 6.4f, Ink.LAMP, (.10f + .16f * lit.night) * lamp + j * .25f); over()
            if (kit.ready("shell$suffix")) kit.draw(kit.picture("shell$suffix"), x, y + TALL / 2, WIDE, TALL, 0f, body)
            wheels(x, WIDE, floatArrayOf(-.385f, -.215f, .215f, .385f), false)
            dress(r.level[c.ordinal], x, y, i)
            if (lit.night > .05f) { add(); for (s in floatArrayOf(-1f, 1f)) glow(x + s * WIDE * .452f, y + TALL * .755f, 1.5f, Ink.LAMP, .6f * lit.night * lamp); over() }
        }
        if (seen(0f) || seen(ENGINE / 2)) {
            val y = FOOT + shake(-1) + jolt[0] * jolt[0] * .1f; val n = "loco$suffix"
            if (kit.ready(n)) { val p = kit.picture(n); val eh = ENGINE * p.regionHeight / p.regionWidth; wheels(0f, ENGINE, floatArrayOf(-.21f, -.06f, .09f), true); wheels(0f, ENGINE, floatArrayOf(-.36f, .26f, .38f), false); kit.draw(p, 0f, y + .22f + eh / 2, ENGINE, eh, 0f, body)
                add(); val hx = -ENGINE * .42f; val hy = y + .22f + eh * .63f; glow(hx, hy, 2.6f, Ink.LAMP, .35f + .5f * lit.night); quad(kit.streak, hx - 9f, hy - 1.6f, 9f, 3.2f, Color(1f, .82f, .5f, .34f * lit.night), Color(1f, .82f, .5f, .34f * lit.night)); over() }
        }
    }
    /** Those who live in the cats' carriage: one walks up and down, the others breathe. */
    /** One by the stove, one on guard, one that walks, one asleep on the cushion, one in the hammock. */
    private fun cats(x: Float, floor: Float, tint: Color) {
        for (k in 0..4) {
            val n = "cat$k"; if (!kit.ready(n)) return; val p = kit.picture(n); val high = floatArrayOf(.70f, 1.1f, .80f, .48f, .52f)[k]; val wide = high * p.regionWidth / p.regionHeight; val walk = k == 2; val t0 = t * .16f; val at = if (walk) .4f + sin(t0) * 1.35f else floatArrayOf(-2.15f, 2.55f, 0f, -.56f, 1.82f)[k]; val up = floatArrayOf(.08f, .08f, .08f, .78f, 1.55f)[k]; val left = !walk || MathUtils.cos(t0) < 0
            if (up < 1f) kit.draw(kit.soft, x + at, floor + up + .02f, wide * 1.1f, .22f, 0f, Ink.DEEP, .5f); kit.batch.setColor(tint.r, tint.g, tint.b, 1f); kit.batch.draw(p, x + at - wide / 2, floor + up + if (walk) abs(sin(t * 5f)) * .03f else 0f, wide / 2, 0f, wide, high, if (left) 1f else -1f, 1 + .018f * sin(t * 1.5f + k * 2), if (walk) sin(t * 5f) * 1.2f else 0f)
        }
    }
    private fun person(f: Folk, x: Float, floor: Float, k: Int, tint: Color, size: Float = 1f) {
        val n = "folk${f.ordinal}"; if (!kit.ready(n)) return
        val p = kit.picture(n); val ph = when (f) { Folk.HIPPO, Folk.BEAR -> 2.75f; Folk.CAT, Folk.DOG, Folk.OTTER, Folk.MOLE, Folk.PARROT -> 2.15f; Folk.PENGUIN, Folk.OWL, Folk.TURTLE -> 2.05f; else -> 2.4f } * size; val pw = ph * p.regionWidth / p.regionHeight
        // They stand and sway with the train; now and then one takes a few steps.
        val walk = sin(t * .13f + k * 2.1f); val going = abs(MathUtils.cos(t * .13f + k * 2.1f)) > .55f; val sx = x + walk * .42f; val hop = if (going) abs(sin(t * 4.2f + k)) * .06f else 0f; val lean = sin(far * .9f + k) * 1.1f + if (going) sin(t * 4.2f + k) * 2.2f else 0f; val left = MathUtils.cos(t * .13f + k * 2.1f) < 0
        kit.draw(kit.soft, sx, floor + .04f, pw * 1.05f, .3f, 0f, Ink.DEEP, .55f)
        kit.batch.setColor(tint.r, tint.g, tint.b, 1f); val breathe = 1 + .008f * sin(t * 1.8f + k)
        kit.batch.draw(p, sx - pw / 2, floor + hop, pw / 2, 0f, pw, ph, if (left) 1f else -1f, breathe, lean)
    }
    /** What a carriage is decked with as it grows: a string of lamps, pennants, a second string. */
    private fun dress(level: Int, x: Float, y: Float, i: Int) {
        val roof = y + TALL * .86f
        fun hang(n: Int, lowest: Float, from: Float, draw: (Float, Float, Int) -> Unit) { for (k in 0..n) { val f = k / n.toFloat() * 2 - 1; draw(x + f * WIDE * .455f, from - lowest * (1 - f * f), k) } }
        if (level >= 50) { var lx = 0f; var ly = 0f; hang(12, .42f, roof + .06f) { ax, ay, k -> if (k > 0) kit.line(lx, ly, ax, ay, .025f, Ink.NIGHT); if (k in 1..11) { val c = if (k % 3 == 0) Ink.CREAM else if (k % 3 == 1) Ink.LAMP else Ink.TEAL; val s = sin(far * 1.4f + k) * 8f; kit.draw(kit.tri, ax, ay - .20f, .36f, .32f, -90f + s, c) }; lx = ax; ly = ay } }
        if (level >= 10) { var lx = 0f; var ly = 0f; val n = if (level >= 100) 14 else if (level >= 25) 10 else 6; hang(n, .22f, roof + .30f) { ax, ay, k -> if (k > 0) kit.line(lx, ly, ax, ay, .02f, Ink.DEEP); lx = ax; ly = ay }; hang(n, .22f, roof + .30f) { ax, ay, k -> kit.draw(kit.disc, ax, ay - .07f, .13f, .15f, 0f, if (level >= 100 && k % 2 == 1) Color.valueOf("F58A5A") else Color.valueOf("FFE2A0")) }; add(); hang(n, .22f, roof + .30f) { ax, ay, k -> glow(ax, ay - .07f, .75f, Ink.LAMP, (.25f + .55f * lit.night) * (.8f + .2f * sin(t * 2.4f + k * 1.3f + i))) }; over() }
        if (level >= 200) { add(); glow(x, y + TALL * .5f, 11f, Ink.LAMP, .10f + .10f * lit.night); over() }
    }

    /** Everything but the buttons. `aim`: the carriage that is looked at (-2 for none); `waiting`: who stands on the platform. */
    fun draw(ui: Ui, r: Railway, waiting: List<Folk>) {
        val b = kit.batch; val flat = ui.cam.combined
        cam.setToOrtho(false, w / near, h / near); cam.position.set(eye, h / near / 2 - rail / near, 0f); cam.update()
        b.end()
        land.on { b.projectionMatrix = flat; b.begin(); over(); outside(); b.end() }
        train.on { b.projectionMatrix = cam.combined; b.begin(); over(); rolling(r); platform(waiting); b.end() }
        b.projectionMatrix = flat; b.begin(); b.setColor(Color.WHITE)
        b.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA)
        b.draw(land.texture, 0f, shore, w, h - shore, 0f, shore / h, 1f, 1f)
        mirror(land.texture, shore, 0f, 1f, 0f)
        over(); before?.let { bank(it, 1 - fade) }; bank(now, if (before != null) fade else 1f)
        // The causeway, just above the water.
        val dark = lit.deep.cpy().lerp(Ink.DEEP, .55f); val k = near
        kit.box(0f, rail - .10f * k, w, .13f * k, dark); kit.box(0f, rail + .03f * k, w, .035f * k, lit.tint.cpy().lerp(Ink.MIST, .5f), .8f)
        val gap = 1.55f * k; var x = floorMod(far * k + (w / 2 - eye * k), gap) - gap; while (x < w + gap) { kit.box(x, rail - .34f * k, .20f * k, .26f * k, dark); x += gap }
        b.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA); mirror(train.texture, rail, max(0f, rail - 6.2f * k), 0f, 1f)
        b.setColor(Color.WHITE); b.draw(train.texture, 0f, 0f, w, h, 0f, 0f, 1f, 1f); over()
        if (kit.ready("reed0")) reeds()
        air()
        starAt()?.let { (sx, sy) -> add(); glow(sx, sy, 2.4f, Ink.LAMP, .9f); quadTail(sx, sy); over(); if (kit.ready("star")) kit.draw(kit.picture("star"), sx, sy, .95f, .95f, t * 90) }
        add(); for (p in bits) if (p.glow) glow(p.x, p.y, p.size * 2.6f, p.color, 1 - p.age / p.life); over(); for (p in bits) if (!p.glow) kit.draw(kit.petal, p.x, p.y, p.size, p.size, p.turn, p.color, 1 - p.age / p.life)
        for (f in flies) { val q = f.age / f.life; val pop = if (q < .1f) .6f + q * 5 else if (q < .2f) 1.1f - (q - .1f) else 1f; kit.write(f.s, f.x, f.y, f.high * pop, px, f.color, alpha = (1 - q).coerceAtMost(.35f) / .35f, shade = Ink.NIGHT) }
        talk?.let { (who, s, left) -> seats(r).firstOrNull { it.third == who }?.let { (_, x, _) -> val (sx, sy) = toScreen(x, FOOT + TALL * LOW + 3.0f); if (sx in 1f..w - 1f) { val a = min(1f, min(left * 3, (3.6f - left) * 5)); val wide = s.length * .30f + .7f; val at = sx.coerceIn(wide / 2 + .1f, w - wide / 2 - .1f); kit.card(at - wide / 2, sy, wide, .74f, px, Ink.PAPER, a, round = .7f); kit.draw(kit.dot, sx, sy + .03f, .2f, .2f, 45f, Ink.PAPER, a); kit.write(s, at, sy + .37f, .33f, px, Ink.NIGHT, big = false, alpha = a) } } }
    }
    private fun quadTail(x: Float, y: Float) { for (k in 1..9) glow(x + k * .42f, y + k * .11f, 1.1f - k * .09f, Ink.CREAM, .42f - k * .04f) }
    /** The upper half of a picture of the whole screen, seen in the water below a line. */
    private fun mirror(p: Texture, line: Float, down: Float, all: Float, over: Float) {
        val b = kit.batch; b.shader = water
        water.setUniformf("u_time", t % 600f); water.setUniformf("u_run", far % 500f); water.setUniformf("u_size", w, h); water.setUniformf("u_deep", lit.deep.r, lit.deep.g, lit.deep.b); water.setUniformf("u_over", over)
        water.setUniformf("u_calm", when (now) { Land.SALT -> .75f; Land.SNOW -> .55f; Land.PADDY -> .3f; Land.SEA -> 0f; else -> .12f })
        val a = Color(0f, 0f, 0f, 1f).toFloatBits(); val z = Color(1f, 0f, 0f, 1f).toFloatBits(); val v0 = line / h; val v1 = min(1f, (2 * line - down) / h)
        b.draw(p, floatArrayOf(0f, down, z, 0f, v1, 0f, line, a, 0f, v0, w, line, a, 1f, v0, w, down, z, 1f, v1), 0, 20); b.shader = null
    }
    private fun platform(waiting: List<Folk>) {
        if (stood <= 0f || !kit.ready("platform")) return
        val u = if (leaving > 0f) leaving * leaving * 24f else -(1 - stood) * (1 - stood) * (1 - stood) * 24f
        val p = kit.picture("platform"); val pw = 13f; val ph = pw * p.regionHeight / p.regionWidth; val x = eye + u
        kit.draw(p, x, ph / 2 - .75f, pw, ph, 0f, lit.tint.cpy().lerp(Color.WHITE, .35f))
        if (lit.night > .05f) { add(); for (s in floatArrayOf(-1f, 1f)) glow(x + s * pw * .43f, ph * .86f - .75f, 3f, Ink.LAMP, .6f * lit.night); over() }
        if (leaving == 0f) for ((i, f) in waiting.withIndex()) person(f, x + (i - (waiting.size - 1) / 2f) * 2.5f, .16f, i + 40, lit.tint.cpy().lerp(Color.WHITE, .6f), 1.28f)
    }
    private fun reeds() {
        // Tufts and floating things close by, quicker than all the rest.
        val cell = 4.2f; val s = far * 1.35f; val first = floor(-s / cell).toInt() - 1
        for (k in first..first + (w / cell).toInt() + 3) {
            val q = Random(k * 7919 + now.ordinal); if (q.nextFloat() > .62f) continue
            val kind = when (now) { Land.PADDY -> q.nextInt(3); Land.SNOW, Land.SALT -> 3; Land.SEA -> 3; Land.CITY -> if (q.nextBoolean()) 4 else 3; else -> listOf(1, 2, 4).random(q) }; val p = kit.picture("reed$kind"); val size = (.9f + q.nextFloat() * .7f) * floatArrayOf(2.3f, 1.7f, 1.5f, 1.5f, .8f)[kind]
            val x = k * cell + s + q.nextFloat() * 2.4f; val y = rail - 2.2f - q.nextFloat() * 1.8f; val ph = size * p.regionHeight / p.regionWidth.coerceAtLeast(1)
            kit.draw(p, x, y + ph / 2 + if (kind == 4) sin(t + k) * .05f else 0f, size, ph, if (kind < 2) sin(t * .9f + k) * 2.5f else 0f, lit.tint.cpy().lerp(lit.deep, .12f)); if (kind == 4) { add(); glow(x, y + ph * .5f, 2.4f, Ink.LAMP, .25f + .4f * lit.night); over() }
        }
    }
    /** What drifts in the air: snow, petals, fireflies. */
    private fun air() {
        if (now == Land.CITY || (now == Land.PADDY || now == Land.SEA || now == Land.SALT) && lit.night < .4f) return
        val glows = now != Land.SNOW && now != Land.BLOSSOM; if (glows) add()
        for ((i, m) in motes.withIndex()) {
            val x = m.x * w * 1.05f; val y = rail - 3f + m.y * (h - rail + 3f)
            if (now == Land.SNOW) kit.draw(kit.disc, x, y, .11f * m.z, .11f * m.z, 0f, Ink.WHITE, .8f * m.z) else if (now == Land.BLOSSOM) kit.draw(kit.petal, x, y, .24f * m.z, .24f * m.z, m.turn * 2, Color.valueOf("F6D9CC"), .9f * m.z)
            else if (i % 3 == 0 && now == Land.PADDY) glow(x, rail - 2f + m.y * 4.5f, .5f, Color.valueOf("D9F08A"), max(0f, sin(t * 1.3f + i)) * .8f * lit.night)
        }
        if (glows) over()
    }
    /** How bright it is where the buttons are, for the title: 0 day, 1 night. */
    val night get() = lit.night
    /** For the picture of the whole train: from the engine to the last carriage. */
    fun whole(r: Railway): Float = ((w - .4f) / (x(r.train.size - 1) + WIDE / 2 + ENGINE / 2)).coerceIn(.44f, .72f)
    fun clamp(r: Railway) { goal = goal.coerceIn(-1f, x(r.train.size - 1) + 1.5f); }
    override fun dispose() { land.dispose(); train.dispose(); water.dispose() }
}
