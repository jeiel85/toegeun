package com.jeiel85.toegeun.view

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.math.Vector3
import com.jeiel85.toegeun.core.Car
import com.jeiel85.toegeun.core.Craft
import com.jeiel85.toegeun.core.Express
import com.jeiel85.toegeun.core.Folk
import com.jeiel85.toegeun.core.Goal
import com.jeiel85.toegeun.core.Railway
import com.jeiel85.toegeun.core.Rules
import com.jeiel85.toegeun.core.Tally
import com.jeiel85.toegeun.core.big
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

enum class Place { LOGO, TITLE, PLAY, DESK }
/** What lies over the place. */
enum class Over { NONE, EXPRESS, CRAFT, LOST, SHOP, LINE, BACK, GREET, BOXES, TERMINUS, SETTINGS, HOW, CREDITS, WIPE }

/** The whole game: which screen is up, what is done when something is touched, and what is remembered. How the screens look is in Hud, Pages and Desk. */
class Game(internal val host: Host) : ApplicationAdapter() {
    lateinit var kit: Kit; private set
    lateinit var ui: Ui; private set
    lateinit var scene: Scene; private set
    internal lateinit var ears: Ears
    private lateinit var hud: Hud; private lateinit var pages: Pages; private lateinit var desk: Desk
    var r = Railway(); private set
    var place = Place.LOGO; private set
    var over = Over.NONE; private set
    internal var since = 0f; internal var opened = 0f
    /** Set where time is given by hand (pictures): the length of a frame, and a size of its own. */
    var tick = 0f
    var wide = 0
    var tall = 0
    /** How many levels one press buys: 1, 10, or as many as there is money for (0). */
    internal var many = 1
    /** Only the land and the train are seen. */
    internal var view = false
    internal var notices = false; internal var thrifty = false
    internal var came: Railway.Back? = null; internal var boxes = emptyList<Int>(); internal var fresh = emptySet<Int>()
    internal var word = ""; internal var wordFor = 0f
    private var untilStar = 40f; private var second = 0f; private var untilSave = 10f; private var pilot = 0f
    private var started = false
    /** Pictures still to be got ready while the studio's mark is up. */
    internal var ready = false
    internal var shownMoney = 0.0
    private var told = ""; private var placed = ""

    val now get() = host.now
    private fun hourAt(t: Long) = Math.floorMod(t + host.ahead, 86_400L) / 3600f
    internal val clock get() = hourAt(now)
    internal val hour get() = clock.toInt()
    /** What is in the middle: -1 the engine, 0 and up the carriages. */
    internal val pick get() = scene.nearest(r.train.size).let { n -> val g = (-1 until r.train.size).minBy { abs(scene.goal - spotOf(it)) }; if (dragging) n else g }
    internal fun spotOf(i: Int) = if (i < 0) 0f else scene.x(i)
    private var dragging = false

    override fun create() {
        kit = Kit(); ears = Ears(host); ui = Ui(kit, ears); scene = Scene(kit, ears); hud = Hud(this); pages = Pages(this); desk = Desk(this)
        ears.sounds = host.read("sound") != "off"; ears.music = host.read("music") != "off"; ears.shakes = host.read("feel") != "off"; notices = wished && host.lets; thrifty = host.read("thrift") == "on"
        host.read("save").takeIf { it.isNotEmpty() }?.let { s -> val old = Railway.read(s); if (old != null) r = old else { host.write("broken", s); host.tell("the save could not be read") } }
        started = true; wake(); scene.goal = spotOf(0); scene.eye = scene.goal; fit(); Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = object : InputAdapter() {
            private val v = Vector3(); private var onLand = false; private var x0 = 0f; private var y0 = 0f; private var last = 0f; private var far = false; private var at = 0L
            private fun at(x: Int, y: Int): Vector3 { v.set(x * (if (wide > 0) 1f else 1f), y.toFloat(), 0f); return ui.cam.unproject(v) }
            override fun touchDown(x: Int, y: Int, pointer: Int, button: Int): Boolean {
                host.tell("touch $x,$y"); if (pointer != 0) return true
                if (place == Place.LOGO) { if (ready) go(Place.TITLE); return true }
                val p = at(x, y); x0 = p.x; y0 = p.y; last = p.x; far = false; at = System.nanoTime(); onLand = !ui.down(p.x, p.y) && place == Place.PLAY && over == Over.NONE; return true
            }
            override fun touchDragged(x: Int, y: Int, pointer: Int): Boolean {
                if (pointer != 0 || !onLand) return true; val p = at(x, y); if (abs(p.x - x0) > .35f) far = true
                if (far && !view) { dragging = true; scene.goal -= (p.x - last) / scene.near; scene.clamp(r); scene.eye = scene.goal }; last = p.x; return true
            }
            override fun touchUp(x: Int, y: Int, pointer: Int, button: Int): Boolean {
                if (pointer != 0) return true; val p = at(x, y)
                if (!onLand) ui.up(p.x, p.y) else if (far && !view) { val quick = (p.x - x0) / max(.05f, (System.nanoTime() - at) / 1e9f); var n = scene.nearest(r.train.size); if (abs(quick) > 9f && abs(p.x - x0) > .8f && abs(spotOf(n) - scene.goal) < Scene.STEP * .5f) { val way = if (quick < 0) 1 else -1; if ((spotOf(n) - scene.goal) * way <= .4f) n = (n + way).coerceIn(-1, r.train.size - 1) }; dragging = false; look(n) } else touch(p.x, p.y)
                dragging = false; onLand = false; return true
            }
            override fun touchCancelled(x: Int, y: Int, pointer: Int, button: Int): Boolean { ui.let(); if (dragging) { dragging = false; look(scene.nearest(r.train.size)) }; onLand = false; return true }
            override fun keyDown(key: Int): Boolean { if (key == Input.Keys.BACK || key == Input.Keys.ESCAPE) { back(); return true }; return false }
        }
    }
    private fun fit() { val w = if (wide > 0) wide else Gdx.graphics.width; val h = if (tall > 0) tall else Gdx.graphics.height; if (w == 0 || h == 0) return; ui.resize(w, h, if (wide > 0) 60 else Gdx.graphics.safeInsetTop, if (wide > 0) 30 else Gdx.graphics.safeInsetBottom); scene.resize(ui.w, ui.h, ui.px); hud.fit() }
    override fun resize(width: Int, height: Int) = fit()

    // ---- coming and going
    /** What came in while nobody looked. */
    private fun wake() { r.dawn((now + host.ahead) / 86_400); val b = r.back(now) { hourAt(it).toInt() }; if (b != null && b.seconds >= 60 && b.money > 0) { came = b; if (place == Place.PLAY && over == Over.NONE) show(Over.BACK) }; keep() }
    /** The player wants notices. Whether they come is up to the device too: `notices`. */
    private val wished get() = host.read("notice") == "on"
    override fun resume() { if (started) { notices = wished && host.lets; wake() } }
    override fun pause() { if (!started) return; keep(); if (notices) { val e = if (r.express != null && !r.arrived(now)) r.expressBack else 0L; val full = now + r.patience; if (e in (now + 1) until full) host.remind(e, "${Words.name(r.express!!)}이 돌아왔습니다. 유실물 상자를 열어 보세요.") else host.remind(full, "운임이 가득 쌓였습니다. 열차가 기다리고 있습니다.") } }
    internal fun keep() { host.write("save", r.write()) }
    fun go(to: Place) { place = to; since = 0f; view = false; show(if (to == Place.PLAY && came != null) Over.BACK else Over.NONE) }
    fun show(o: Over) { if (over == Over.BACK && o != Over.BACK) came = null; over = o; opened = 0f; if (o != Over.NONE) { view = false; ears.sound("paper", .5f) } }
    /** The back key: closes what is open, and from the title leaves. */
    fun back() { when { place == Place.LOGO -> go(Place.TITLE); over == Over.WIPE || over == Over.HOW || over == Over.CREDITS -> show(Over.SETTINGS); over != Over.NONE -> show(Over.NONE); view -> scenic(false); place == Place.DESK -> go(Place.PLAY); place == Place.PLAY -> { keep(); go(Place.TITLE) }; else -> { keep(); host.leave() } } }
    fun load(s: String) { r = Railway.read(s)!!; scene.reset(); scene.goal = spotOf(0); scene.eye = scene.goal; came = null }

    /** Puts a carriage (-1: the engine) in the middle at once. */
    fun aim(i: Int) { look(i); scene.eye = scene.goal }

    // ---- what the player does
    internal fun say(s: String) { word = s; wordFor = 2.6f }
    internal fun look(i: Int) { scene.goal = spotOf(i); if (!view) scene.wish = Hud.NEAR }
    internal fun scenic(on: Boolean) { view = on; if (on) { scene.wish = scene.whole(r); opened = 0f } else look(scene.nearest(r.train.size)) }
    private fun touch(x: Float, y: Float) {
        scene.starAt()?.let { (sx, sy) -> if (abs(sx - x) < 1.3f && abs(sy - y) < 1.3f) { scene.caught(); val (m, s) = r.wish(hour, now); ears.sound("star"); ears.knock(30, .6f); scene.say("+${big(m)}", sx, sy, .7f, Ink.LAMP); if (s > 0) scene.say("별 +$s", sx, sy - .9f, .55f, Ink.PAPER); return } }
        if (view) { scenic(false); return }
        val i = scene.at(x, y, r.train.size) ?: return; if (i != pick) { look(i); ears.sound("slide", .4f) }
        if (i >= 0) { val m = r.tap(i, hour); scene.tapped(i, m, x, y); ears.sound("tap", .8f, .94f + Random.nextFloat() * .14f); ears.sound("coin", .35f, .9f + Random.nextFloat() * .3f); ears.knock(10, .3f) } else if (r.hornRest <= 0f) horn()
    }
    internal fun horn() { if (r.horn()) { ears.sound("horn", .8f); ears.knock(120, .5f); say("기적이 울리는 ${r.hornLasts.toInt()}초 동안 수입 ×${Words.number(r.times)}") } else ears.sound("no", .6f) }
    private fun levels(c: Car) = when (many) { 0 -> max(1, r.able(c)); else -> many }
    internal fun price(c: Car): Pair<Int, Double> { val n = levels(c); return n to r.price(c, n) }
    internal fun raise(i: Int) {
        val c = r.train[i]; val (n, _) = price(c); val was = Rules.doubled(r.level[c.ordinal])
        if (!r.buy(c, n)) { ears.sound("no", .5f); return }
        val more = Rules.doubled(r.level[c.ordinal]) > was; scene.built(i, more); ears.sound(if (more) "mark" else "build", if (more) .9f else .6f, if (more) 1f else .95f + Random.nextFloat() * .1f); ears.knock(if (more) 40 else 10, if (more) .7f else .25f)
    }
    internal fun tune() { if (r.tune()) { scene.built(-1, false); ears.sound("build", .7f, .8f); ears.knock(14, .3f) } else ears.sound("no", .5f) }
    internal fun couple() { val c = r.coming ?: return; if (r.buy(c)) { scene.coupled(); look(r.train.size - 1); ears.sound("couple"); ears.knock(60, .8f); say("${Words.name(c)}이 연결됐습니다"); keep() } else ears.sound("no", .5f) }
    internal fun shift(way: Int) { val i = pick; val to = i + way; if (i < 0 || !r.move(i, to)) return; ears.sound("couple", .55f, 1.2f); ears.knock(25, .5f); look(to); scene.eye = scene.goal; scene.swapped(i, to) }
    internal fun arrange() { if (r.arrange(hour)) { ears.sound("couple"); ears.knock(50, .7f); say("가장 잘 버는 순서로 정렬했습니다") } else say("이미 가장 좋은 순서입니다") }
    internal fun take(f: Folk) { if (r.board(f)) { ears.sound("board"); ears.knock(20, .4f); say("${Words.name(f)} 탑승 · ${Words.effect(f)}"); if (r.doors == 0) ears.sound("door", .7f); keep() } }
    internal fun others() { if (r.stars < Rules.AGAIN_STARS) { say("별이 모자랍니다"); ears.sound("no") } else { r.spend(Rules.AGAIN_STARS); r.other(); ears.sound("paper") } }
    internal fun leaveTown() { val n = r.depart(); if (n > 0) { ears.sound("depart"); ears.knock(200, .6f); look(0); scene.eye = -9f; show(Over.NONE); say("도장 ${n}개를 받았습니다. 공방에서 쓸 수 있습니다"); keep() } }
    internal fun make(c: Craft) { if (r.buy(c)) { ears.sound("stamp"); ears.knock(30, .6f); keep() } else ears.sound("no", .5f) }
    internal fun send(e: Express) { if (r.send(e, now)) { ears.sound("horn", .5f, 1.3f); keep(); if (!notices && (wished || host.read("asked").isEmpty())) { host.write("asked", "1"); host.askNotices { notices = it; host.write("notice", if (it) "on" else "off") } } } }
    internal fun open() { val had = r.found.indices.filter { r.found[it] > 0 }.toSet(); boxes = r.unpack(now); if (boxes.isEmpty()) return; fresh = boxes.filter { it !in had }.toSet(); ears.sound("unpack"); show(Over.BOXES); keep() }
    internal fun reward(g: Goal) { if (r.reward(g)) { ears.sound("ticket"); ears.knock(20, .5f); say("별 ${g.stars}개를 받았습니다"); keep() } }
    internal fun greet() { val g = r.greet(); if (g > 0) { ears.sound("star"); say("별 ${g}개를 받았습니다"); keep() }; show(Over.NONE) }
    internal fun paint(k: Int) { val had = r.coats[k]; if (r.paint(k, Words.coats[k].second)) { ears.sound(if (had) "paper" else "stamp"); keep() } else if (k != r.coat) { ears.sound("no"); say(if (Words.coats[k].second < 0) "첫 승차 꾸러미에 들어 있습니다" else "별이 모자랍니다") } }
    internal fun jump() { val b = r.jump(now) { hourAt(it).toInt() }; if (b == null) { say("별이 모자랍니다"); ears.sound("no") } else { ears.sound("depart", .8f); came = b; show(Over.BACK); keep() } }
    /** Shows an ad and then does what it was watched for; without an ad where the ads are bought off. */
    internal fun ad(then: () -> Unit) {
        val t = host.trade; if (r.adsLeft <= 0) { say("오늘 볼 수 있는 만큼 다 보셨습니다"); return }
        if (t.free) { r.watched(); then(); keep(); return }
        if (!t.ready) { say("지금은 볼 수 있는 광고가 없습니다"); return }
        t.watch { ok -> if (ok) { r.watched(); then(); keep() } }
    }
    internal fun twice() = ad { r.twice(now); ears.sound("ready"); say("수입 두 배: ${com.jeiel85.toegeun.core.span((r.boost - now).toDouble())}") }
    internal fun wipe() { r = r.anew(); came = null; scene.reset(); look(0); keep(); go(Place.TITLE) }
    /** Hands over what was paid for. First it is written down, then the shop is told. */
    private fun handOver() { for (p in host.trade.due()) { val new = r.hand(p.mark, p.ware.stars, if (p.ware == Ware.STARTER) 3 else -1); keep(); host.trade.settle(p); if (new) { ears.sound("ready"); say(if (p.ware.stars > 0) "별 ${p.ware.stars}개를 받았습니다" else "광고가 없어졌습니다") } } }

    override fun render() {
        val from = System.nanoTime(); val dt = if (tick > 0f) tick else Gdx.graphics.deltaTime.coerceAtMost(1f / 15); since += dt; opened += dt; wordFor -= dt
        if (place == Place.LOGO) { ready = kit.ahead(18) { listOf("moon", "clouds", "shell", "loco", "wheel0", "wheel1", "bellows", "star") + Scene.strips(r.land) + r.train.map { Scene.INTERIORS[it.ordinal] } } && since > .5f; if (ready && since > 2.2f) go(Place.TITLE) }
        if (place != Place.LOGO) {
            // Time goes on by the clock on the wall, also when a frame took long.
            val still = place != Place.PLAY
            if (r.step(if (tick > 0f) tick else Gdx.graphics.deltaTime.coerceAtMost(2f), hour, now)) { ears.sound("bell", .8f); ears.knock(30, .4f); keep(); if (place == Place.PLAY && !r.terminus) say("${Words.stop(r.line, r.station - 1)}에 도착했습니다") }
            second -= dt; if (second <= 0f) { second = 1f; r.dawn((now + host.ahead) / 86_400); handOver(); if (place == Place.PLAY && over == Over.NONE && !r.greeted && r.tally(Tally.LEVELS) >= 15 && r.doors == 0 && !view) show(Over.GREET) }
            untilSave -= dt; if (untilSave <= 0f) { untilSave = 10f; keep() }
            pilot -= dt; if (pilot <= 0f && r.doors == 0) { pilot = .7f; val n = r.train.size; if (r.drive(hour) > 0 && r.train.size > n) scene.coupled() }
            if (place == Place.PLAY && over == Over.NONE && r.tally(Tally.LEVELS) > 5) { untilStar -= dt; if (untilStar <= 0f) { untilStar = 55f + Random.nextFloat() * 70f; scene.drop() } }
            if (view) scene.stroll(r, opened); scene.rail = hud.rail; scene.step(dt, r, clock, r.doors > 0, still || over != Over.NONE)
            val d = r.money - shownMoney; shownMoney = if (abs(d) < 1 || d < 0) r.money else shownMoney + d * (1 - kotlin.math.exp(-9f * dt))
        }
        ears.play(if (place == Place.LOGO) "" else "ride", dt, over != Over.NONE || place == Place.DESK)
        Gdx.gl.glClearColor(Ink.DEEP.r, Ink.DEEP.g, Ink.DEEP.b, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        ui.begin(dt); kit.batch.begin()
        when (place) { Place.LOGO -> pages.logo(); Place.TITLE -> { scene.draw(ui, r, emptyList()); pages.title() }; Place.PLAY -> { scene.draw(ui, r, r.choice); hud.draw() }; Place.DESK -> desk.draw() }
        if (place != Place.LOGO && over != Over.NONE) { pages.draw(over); if (place == Place.PLAY && over in listOf(Over.EXPRESS, Over.CRAFT, Over.LOST, Over.SHOP)) hud.nav(over) }; if (place == Place.PLAY || over != Over.NONE) hud.word()
        kit.batch.end(); if (place == Place.TITLE || place == Place.PLAY) kit.ahead(4) { emptyList() }
        if (host.heard) { val at = "screen $place $over"; if (at != told) { told = at; host.tell(at) }; val p = "places ${ui.places}"; if (p != placed) { placed = p; host.tell(p) } }
        if (thrifty && tick <= 0f) { val spent = (System.nanoTime() - from) / 1_000_000; if (spent < 32) Thread.sleep(32 - spent) }
    }
    internal fun set(name: String, on: Boolean) { host.write(name, if (on) "on" else "off"); when (name) { "sound" -> ears.sounds = on; "music" -> ears.music = on; "feel" -> ears.shakes = on; "thrift" -> thrifty = on; "notice" -> if (on) host.askNotices { notices = it; host.write("notice", if (it) "on" else "off"); if (!it) say("알림이 막혀 있습니다. 휴대폰 설정에서 켤 수 있습니다") } else { notices = false; host.remind(0, "") } } }
    override fun dispose() { scene.dispose(); ears.dispose(); kit.dispose() }
}
