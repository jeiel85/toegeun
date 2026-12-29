package com.jeiel85.toegeun.view

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.graphics.g2d.PixmapPacker
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.TimeUtils
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** The colours of the game: see art/STYLE.md. */
object Ink {
    val NIGHT = Color.valueOf("16213A"); val DEEP = Color.valueOf("0D1526"); val TEAL = Color.valueOf("2F5D73"); val MIST = Color.valueOf("A9C3C4"); val LAMP = Color.valueOf("F4B24A"); val RED = Color.valueOf("C8432E"); val RUST = Color.valueOf("8E2C20")
    val CREAM = Color.valueOf("F3E6CC"); val PAPER = Color.valueOf("FBF3E0"); val SAND = Color.valueOf("DDCBA6"); val GREY = Color.valueOf("7C7A74"); val LEAF = Color.valueOf("4E7A5B"); val WHITE: Color = Color.WHITE
}

private val EDGE = floatArrayOf(1f, 0f, .7f, .7f, 0f, 1f, -.7f, .7f, -1f, 0f, -.7f, -.7f, 0f, -1f, .7f, -.7f)

/** Pictures, letters and simple shapes. Lengths are in the units of the camera in use. */
class Kit : Disposable {
    val batch = SpriteBatch(4000)
    private val pictures = HashMap<String, TextureRegion>()
    private val fonts = HashMap<String, BitmapFont>()
    /** The sizes letters are made in. Each serves for what is up to a quarter smaller, so that a word growing on the screen does not ask for another one at every step. */
    private val sizes = intArrayOf(24, 32, 42, 56, 76, 102, 136, 180, 240)
    /** The letters of all sizes lie together on a few pictures. (A picture for each size came to a hundred and more megabytes in a minute of play.) */
    private val letters = PixmapPacker(1024, 512, Pixmap.Format.RGBA8888, 2, false, PixmapPacker.GuillotineStrategy())
    private var waiting: ArrayDeque<String>? = null
    /** On how many pictures the letters lie (of two megabytes each, and two more where they are drawn from). */
    val sheets get() = letters.pages.size
    private val title = FreeTypeFontGenerator(Gdx.files.internal("fonts/title.ttf")); private val words = FreeTypeFontGenerator(Gdx.files.internal("fonts/words.ttf"))
    private val layout = GlyphLayout()
    val dot: TextureRegion; val disc: TextureRegion; val soft: TextureRegion; val ring: TextureRegion; val streak: TextureRegion; val fade: TextureRegion; val petal: TextureRegion; val tri: TextureRegion; private val paper: NinePatch; private val brim: NinePatch

    init {
        fun paint(w: Int, h: Int, mip: Boolean = true, f: (Float, Float) -> Float): TextureRegion {
            val p = Pixmap(w, h, Pixmap.Format.RGBA8888); p.blending = Pixmap.Blending.None
            for (y in 0 until h) for (x in 0 until w) { val a = f((x + .5f) / w * 2 - 1, (y + .5f) / h * 2 - 1).coerceIn(0f, 1f); p.drawPixel(x, y, (0xFFFFFF00L or (a * 255).toLong()).toInt()) }
            val t = Texture(p, mip); t.setFilter(if (mip) Texture.TextureFilter.MipMapLinearLinear else Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); p.dispose(); return TextureRegion(t)
        }
        dot = paint(4, 4) { _, _ -> 1f }
        disc = paint(128, 128) { x, y -> (1 - hypot(x, y)) * 40 }
        ring = paint(128, 128) { x, y -> val d = hypot(x, y); min((1 - d) * 40, (d - .84f) * 40) }
        soft = paint(128, 128) { x, y -> max(0f, 1 - hypot(x, y)).let { it * it } }
        streak = paint(128, 16) { x, y -> (1 - abs(x)) * (1 - abs(y)) * 1.6f }
        fade = paint(4, 64) { _, y -> (1 - (y + 1) / 2).let { it * it * (3 - 2 * it) } }
        petal = paint(32, 32) { x, y -> (1 - hypot(x, y * 1.9f)) * 8 }
        tri = paint(64, 64) { x, y -> min((1 - abs(y) - (x + 1) / 2) * 20, (x + .92f) * 30) }
        // Card with softly uneven edges, and the thin line printed inside its edge.
        val r = kotlin.random.Random(4); val grain = FloatArray(97) { r.nextFloat() }
        fun corner(x: Float, y: Float, inset: Float, round: Float): Float { val dx = max(0f, abs(x) - (1 - inset - round)); val dy = max(0f, abs(y) - (1 - inset - round)); return round - hypot(dx, dy) }
        paper = NinePatch(paint(96, 96, false) { x, y -> corner(x, y, .03f, .34f) * 44 - grain[((x + 2) * 41 + (y + 2) * 29).toInt() % 97] * .35f }, 24, 24, 24, 24)
        brim = NinePatch(paint(96, 96, false) { x, y -> val d = corner(x, y, .17f, .22f); min(d * 44, (.045f - d) * 44) }, 30, 30, 30, 30)
    }
    /** A piece of card. `px` is how many pixels a unit is. */
    fun card(x: Float, y: Float, w: Float, h: Float, px: Float, color: Color, alpha: Float = 1f, line: Color? = null, round: Float = 1f) {
        batch.setColor(Color.WHITE); val k = round * 1.15f / 108f; paper.scale(k / paper.scaleNow, k / paper.scaleNow); paper.scaleNow = k
        paper.color = Color(color.r, color.g, color.b, color.a * alpha); paper.draw(batch, x, y, w, h)
        if (line != null) { brim.scale(k / brim.scaleNow, k / brim.scaleNow); brim.scaleNow = k; brim.color = Color(line.r, line.g, line.b, line.a * alpha); brim.draw(batch, x, y, w, h) }
    }
    private val scales = HashMap<NinePatch, Float>()
    private var NinePatch.scaleNow: Float get() = scales[this] ?: 1f; set(v) { scales[this] = v }

    fun picture(name: String): TextureRegion = pictures.getOrPut(name) {
        TextureRegion(Texture(Gdx.files.internal("gfx/$name.webp").let { if (it.exists()) it else Gdx.files.internal("gfx/$name.png") }, true).also { it.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear) })
    }
    /** Makes what will be wanted before it is (first the letters, then the pictures in `names`), for about so many milliseconds each time it is called. True once all is there. */
    fun ahead(ms: Int, names: () -> List<String>): Boolean {
        val end = TimeUtils.millis() + ms
        val w = waiting ?: ArrayDeque(names()).also { waiting = it; for (s in sizes) { if (s < 140) font(true, s.toFloat()); if (s < 60) font(false, s.toFloat()) } }
        while (w.isNotEmpty() && TimeUtils.millis() < end) { val n = w.removeFirst(); if (ready(n)) picture(n) }
        return w.isEmpty()
    }
    /** Lets go of a picture that will not be wanted for a while. */
    fun drop(name: String) { pictures.remove(name)?.texture?.dispose() }
    /** How many pictures are held. */
    val held get() = pictures.size
    /** Whether there is such a picture. (Remembered: to look for it means to open the app's package, and this is asked for everything in every frame.) */
    private val there = HashMap<String, Boolean>()
    fun ready(name: String) = there.getOrPut(name) { Gdx.files.internal("gfx/$name.png").exists() }

    /** A font so many pixels high (made once for each size asked for, sizes rounded so that there are few). */
    private fun font(big: Boolean, pixels: Float): BitmapFont {
        val size = sizes.firstOrNull { it >= pixels * .96f } ?: sizes.last()
        return fonts.getOrPut("$big$size") {
            (if (big) title else words).generateFont(FreeTypeFontGenerator.FreeTypeFontParameter().also { it.size = size; it.incremental = true; it.characters = "0123456789 "; it.minFilter = Texture.TextureFilter.Linear; it.magFilter = Texture.TextureFilter.Linear; it.packer = letters })
                .also { it.setUseIntegerPositions(false) }
        }
    }

    /** Writes something `high` units high, its middle line at `y`; `px` is how many pixels a unit is. Gives back how wide it is. */
    fun write(s: String, x: Float, y: Float, high: Float, px: Float, color: Color, align: Int = Align.center, big: Boolean = true, alpha: Float = 1f, shade: Color? = null, within: Float = 0f): Float {
        val f = font(big, high * px); val scale = high * .72f / f.capHeight
        f.data.setScale(scale); layout.setText(f, s, Color.WHITE, 0f, Align.left, false)
        if (within > 0f && layout.width > within) { f.data.setScale(scale * within / layout.width); layout.setText(f, s, Color.WHITE, 0f, Align.left, false) }
        val left = when { align and Align.right != 0 -> x - layout.width; align and Align.left != 0 -> x; else -> x - layout.width / 2 }
        val up = y + f.capHeight / 2
        // (A dark edge all round, so that words are read on whatever lies behind them, and a little depth below. The nine copies lie over one another: together they cover as much as the words themselves, also while these fade.)
        if (shade != null) { layout.setText(f, s, Color(shade.r, shade.g, shade.b, 1f - (1f - min(1f, shade.a * alpha)).toDouble().pow(1.0 / 9).toFloat()), 0f, Align.left, false); val e = high * .048f; for (k in EDGE.indices step 2) f.draw(batch, layout, left + EDGE[k] * e, up + EDGE[k + 1] * e); f.draw(batch, layout, left + high * .02f, up - high * .095f) }
        layout.setText(f, s, Color(color.r, color.g, color.b, color.a * alpha), 0f, Align.left, false); f.draw(batch, layout, left, up)
        val w = layout.width; f.data.setScale(1f); return w
    }

    /** How wide words would be. */
    fun width(s: String, high: Float, px: Float, big: Boolean = false): Float { val f = font(big, high * px); f.data.setScale(high * .72f / f.capHeight); layout.setText(f, s, Color.WHITE, 0f, Align.left, false); f.data.setScale(1f); return layout.width }

    fun draw(p: TextureRegion, x: Float, y: Float, w: Float, h: Float, turn: Float = 0f, color: Color = Color.WHITE, alpha: Float = 1f) {
        batch.setColor(color.r, color.g, color.b, color.a * alpha); batch.draw(p, x - w / 2, y - h / 2, w / 2, h / 2, w, h, 1f, 1f, turn)
    }
    fun box(x: Float, y: Float, w: Float, h: Float, color: Color, alpha: Float = 1f) { batch.setColor(color.r, color.g, color.b, color.a * alpha); batch.draw(dot, x, y, w, h) }
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, wide: Float, color: Color, alpha: Float = 1f) {
        val dx = x1 - x0; val dy = y1 - y0; val l = kotlin.math.hypot(dx, dy); batch.setColor(color.r, color.g, color.b, color.a * alpha)
        batch.draw(dot, x0, y0 - wide / 2, 0f, wide / 2, l, wide, 1f, 1f, MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees)
    }
    /** A plain rounded shape. */
    fun plate(x: Float, y: Float, w: Float, h: Float, cut: Float, color: Color, alpha: Float = 1f) {
        box(x + cut, y, w - 2 * cut, h, color, alpha); box(x, y + cut, cut, h - 2 * cut, color, alpha); box(x + w - cut, y + cut, cut, h - 2 * cut, color, alpha)
        for ((cx, cy) in arrayOf(x + cut to y + cut, x + w - cut to y + cut, x + cut to y + h - cut, x + w - cut to y + h - cut)) draw(disc, cx, cy, cut * 2, cut * 2, 0f, color, alpha)
    }
    override fun dispose() { batch.dispose(); pictures.values.forEach { it.texture.dispose() }; fonts.values.forEach { it.dispose() }; letters.pages.forEach { it.texture?.dispose() }; letters.dispose(); title.dispose(); words.dispose(); listOf(dot, disc, soft, ring, streak, fade, petal, tri).forEach { it.texture.dispose() }; paper.texture.dispose(); brim.texture.dispose() }
}
