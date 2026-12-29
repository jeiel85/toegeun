package com.jeiel85.toegeun.view

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import com.jeiel85.toegeun.core.Craft
import com.jeiel85.toegeun.core.Express
import com.jeiel85.toegeun.core.Folk
import com.jeiel85.toegeun.core.Lost
import com.jeiel85.toegeun.core.Rules
import com.jeiel85.toegeun.core.big
import com.jeiel85.toegeun.core.span
import com.jeiel85.toegeun.core.whole
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Every page that lies over the land, the studio's mark, and the title. */
internal class Pages(private val g: Game) {
    private companion object { const val PRIVACY = "https://jeiel85.github.io/toegeun/privacy.html" }
    private val ui get() = g.ui; private val kit get() = g.kit; private val r get() = g.r
    private val shade = Color(Ink.DEEP).also { it.a = .8f }

    fun logo() {
        val a = min(1f, min(g.since * 2f, if (g.ready) (2.2f - g.since) * 4 else 1f)).coerceAtLeast(0f); kit.box(0f, 0f, ui.w, ui.h, Ink.DEEP); ui.title("EL Studio", ui.w / 2, ui.h / 2 + .1f, .95f, Ink.CREAM, alpha = a)
        if (!g.ready && g.since > 1.5f) for (k in 0..2) kit.draw(kit.disc, ui.w / 2 + (k - 1) * .4f, ui.h / 2 - 1.1f, .14f, .14f, 0f, Ink.LAMP, .3f + .6f * max(0f, sin(g.since * 5 - k)))
    }
    fun title() {
        kit.draw(kit.fade, ui.w / 2, ui.h - 3.5f, ui.w, 7f, 0f, Ink.DEEP, .45f); val a = min(1f, g.since * 1.6f); val y = min(ui.high - 2.6f, g.scene.rail + Scene.SHORE + 4.6f)
        ui.title("퇴근열차", ui.w / 2, y, 2.05f, Ink.PAPER, alpha = a, shade = shade); if (g.over != Over.NONE) return
        ui.button("타기", if (r.tally(com.jeiel85.toegeun.core.Tally.LEVELS) > 0) "이어서 타기" else "타기", ui.w / 2, ui.low + 2.55f, 4.6f, 1.35f) { g.ears.sound("horn", .6f); g.go(Place.PLAY) }
        ui.link("설정", "설정", ui.w / 2, ui.low + 1.1f, .46f, Ink.PAPER, true) { g.show(Over.SETTINGS) }
    }

    /** A page of paper with a name on it, above the tabs. Gives the left edge, the width and the place of the first line. */
    private class Room(val x: Float, val w: Float, val y: Float, val low: Float) { val mid get() = x + w / 2; val right get() = x + w }
    private fun page(name: String, tall: Float, note: String = "", tab: Boolean = true): Room {
        ui.cover(alpha = .55f * min(1f, g.opened * 6)); val wide = min(ui.w - .4f, 11.5f); val foot = ui.low + (if (tab) Hud.NAV + .15f else .3f); val room = ui.high - .3f - foot; val h = min(tall + 1.6f, room); val rise = (1 - min(1f, g.opened * 5)).let { it * it } * 2f
        val x = ui.w / 2 - wide / 2; val y = (if (tab) foot else ui.low + (ui.high - ui.low - h) / 2) - rise; ui.paper(x, y, wide, h); ui.title(name, x + .45f, y + h - .78f, .68f, Ink.NIGHT, Align.left)
        if (note.isNotEmpty()) ui.words(note, x + wide - 1.35f, y + h - .80f, .38f, Ink.TEAL, Align.right); val p = ui.spot("닫기", x + wide - 1.15f, y + h - 1.2f, .9f, .9f) { g.show(Over.NONE) }; for (s in listOf(45f, -45f)) kit.draw(kit.dot, x + wide - .72f, y + h - .78f, .52f * (1 - p * .1f), .08f, s, Ink.NIGHT)
        return Room(x + .4f, wide - .8f, y + h - 1.6f, y)
    }
    private fun rule(p: Room, y: Float) = kit.line(p.x, y, p.right, y, .025f, Ink.TEAL, .3f)

    fun draw(o: Over) {
        when (o) {
            Over.EXPRESS -> express(); Over.CRAFT -> craft(); Over.LOST -> lost(); Over.SHOP -> shop(); Over.LINE -> line(); Over.BACK -> back(); Over.GREET -> greet(); Over.BOXES -> boxes(); Over.TERMINUS -> terminus()
            Over.SETTINGS -> settings(); Over.HOW -> how(); Over.CREDITS -> credits(); Over.WIPE -> wipe(); Over.NONE -> {}
        }
    }

    private fun express() {
        val p = page("급행", 6.6f); ui.text("일하러 가기 전에 급행을 보내 두면 유실물 상자를 싣고 돌아옵니다.", p.x, p.y - .15f, .36f, p.w, Ink.TEAL, Align.left); val e = r.express; var y = p.y - 1.7f
        if (e != null) {
            val left = (r.expressBack - g.now).coerceAtLeast(0); val got = left == 0L; ui.fit("i_express", p.mid, y - 1.0f, 2.3f, 2.0f, turn = if (got) 0f else 3f * sin(ui.t * 2)); ui.title(if (got) "${Words.name(e)} 도착" else "${Words.name(e)} 운행 중", p.mid, y - 2.6f, .62f)
            if (got) ui.button("상자 열기", "상자 ${e.boxes}개 열기", p.mid, y - 4.1f, 5f, 1.25f, glow = true) { g.open() } else { ui.words("${span(left.toDouble())} 뒤 도착", p.mid, y - 3.45f, .44f, Ink.TEAL); ui.bar(p.x + .5f, y - 4.3f, p.w - 1f, .24f, 1 - left / e.seconds.toFloat()) }
            return
        }
        for (x in Express.entries) { rule(p, y + .75f); ui.fit("i_lost", p.x + .6f, y, 1.0f, 1.1f); ui.title(Words.name(x), p.x + 1.45f, y + .24f, .52f, align = Align.left); ui.words("${span(x.seconds * (if (r.of(Folk.RACCOON) > 0) .8 else 1.0))} · 상자 ${x.boxes}개", p.x + 1.45f, y - .33f, .36f, Ink.TEAL, Align.left); ui.button(Words.name(x), "보내기", p.right - 1.2f, y, 2.4f, .95f, Ink.TEAL) { g.send(x) }; y -= 1.75f }
    }
    private fun craft() {
        val p = page("공방", 12.2f, "도장 ${whole(r.stamps.toLong())}개"); val step = min(1.42f, (p.y - p.low - 1.1f) / Craft.entries.size); var y = p.y - step / 2 + .15f
        for (c in Craft.entries) {
            val l = r.has(c); val full = l >= c.most; rule(p, y - step / 2); ui.title(Words.name(c), p.x, y + .24f, .46f, align = Align.left); if (l > 0 && c.most > 1) ui.words("${l}번 고침", p.x + kit.width(Words.name(c), .46f, ui.px, true) + .2f, y + .22f, .30f, Ink.LEAF, Align.left); ui.words(if (full && c.most == 1) Words.effect(c, l) else Words.effect(c, l), p.x, y - .28f, .33f, Ink.TEAL, Align.left, within = p.w - 2.7f)
            if (full) ui.words("갖춤", p.right - 1.1f, y, .40f, Ink.LEAF) else { val n = c.price(l); ui.button(Words.name(c), "도장 $n", p.right - 1.1f, y, 2.2f, .88f, on = r.stamps >= n) { g.make(c) } }; y -= step
        }
        ui.words("도장은 종점에 닿아 다음 노선으로 떠날 때 받습니다", p.mid, p.low + .50f, .32f, Ink.GREY)
    }
    private fun lost() {
        val p = page("유실물", 13.3f, "${r.items}/${Lost.ALL}"); val step = (p.y - p.low - .25f) / Lost.SHELVES; val size = min(1.35f, step - .65f)
        for (k in 0 until Lost.SHELVES) {
            val y = p.y - step * k; val full = r.shelf(k); val (name, gives) = Words.shelves[k]; ui.title(name, p.x, y - .18f, .38f, align = Align.left); ui.words(gives, p.right, y - .18f, .33f, if (full) Ink.LEAF else Ink.GREY, Align.right)
            for (j in 0 until Lost.EACH) { val i = k * Lost.EACH + j; val cx = p.x + p.w * (j + .5f) / 4; val cy = y - .42f - size / 2; val n = r.found[i]; kit.card(cx - p.w / 8 + .08f, cy - size / 2 - .02f, p.w / 4 - .16f, size, ui.px, if (n > 0) Ink.CREAM else Ink.SAND, if (n > 0) 1f else .55f, round = .6f); ui.fit("lost$i", cx, cy + .08f, size * .82f, size * .74f, if (n > 0) Color.WHITE else Ink.TEAL, if (n > 0) 1f else .22f); if (n > 0) ui.words(Words.items[i], cx, cy - size / 2 + .13f, .20f, Ink.NIGHT, within = p.w / 4 - .3f) }
            kit.box(p.x, y - .46f - size, p.w, .07f, if (full) Ink.LAMP else Ink.GREY, .8f)
        }
    }
    private fun ware(w: Ware, x: Float, y: Float, wide: Float, tall: Float, name: String, what: String, icon: String) {
        val t = g.host.trade; val own = w.once && t.owns(w); kit.card(x, y, wide, tall, ui.px, Ink.CREAM, round = .8f); ui.fit(icon, x + .75f, y + tall / 2, 1.0f, 1.0f); ui.title(name, x + 1.5f, y + tall / 2 + .24f, .44f, align = Align.left, within = wide - 4.2f); ui.words(what, x + 1.5f, y + tall / 2 - .27f, .30f, Ink.TEAL, Align.left, within = wide - 4.2f)
        if (own) ui.words("구매함", x + wide - 1.3f, y + tall / 2, .40f, Ink.LEAF) else ui.button(name, t.label(w), x + wide - 1.3f, y + tall / 2, 2.2f, .86f, on = t.open(w)) { t.buy(w) }
    }
    private fun shop() {
        val p = page("상점", 12.5f); ui.stars(whole(r.stars.toLong()), p.right - 2.9f, p.y + .80f, .56f); val k = min(1f, (p.y - p.low - .3f) / 12.2f); var y = p.y - .05f; fun row(h: Float): Float { y -= h * k; return y }
        ware(Ware.NO_ADS, p.x, row(1.42f), p.w, 1.32f * k, "광고 없애기", "광고로 받던 것을 광고 없이 바로 받습니다", "i_ad"); ware(Ware.STARTER, p.x, row(1.42f), p.w, 1.32f * k, "첫 승차 꾸러미", "별 300개와 한밤 색 열차", "i_ticket")
        val by = row(2.55f); val w3 = (p.w - .3f) / 3; for ((i, w) in listOf(Ware.STARS_S, Ware.STARS_M, Ware.STARS_L).withIndex()) { val x = p.x + i * (w3 + .15f); kit.card(x, by, w3, 2.42f * k, ui.px, Ink.CREAM, round = .8f); for (s in 0..i) ui.fit("star", x + w3 / 2 + (s - i / 2f) * .5f, by + 1.93f * k, .7f * k, .7f * k); ui.title("별 ${whole(w.stars.toLong())}", x + w3 / 2, by + 1.27f * k, .42f); ui.button("별${w.stars}", g.host.trade.label(w), x + w3 / 2, by + .55f * k, w3 - .4f, .76f * k, on = g.host.trade.open(w)) { g.host.trade.buy(w) } }
        ui.title("열차 색", p.x, row(.55f), .42f, align = Align.left); val cy = row(1.95f); val w4 = (p.w - .45f) / 4
        for ((i, c) in Words.coats.withIndex()) {
            val x = p.x + i * (w4 + .15f); val on = r.coat == i; val q = ui.spot("색$i", x, cy, w4, 1.62f * k) { g.paint(i) }; kit.card(x, cy, w4, 1.62f * k, ui.px, if (on) Ink.LAMP else Ink.CREAM, round = .8f); ui.fit("shell" + if (i == 0) "" else "$i", x + w4 / 2, cy + 1.02f * k, w4 - .5f, .98f * k * (1 - q * .05f))
            if (on || r.coats[i]) ui.words(if (on) "${c.first} · 쓰는 중" else c.first, x + w4 / 2, cy + .27f * k, .27f, within = w4 - .2f) else if (c.second < 0) ui.words("${c.first} · 꾸러미", x + w4 / 2, cy + .27f * k, .27f, Ink.TEAL, within = w4 - .2f) else ui.stars("${c.second}", x + w4 / 2 - .52f, cy + .27f * k, .36f)
        }
        ui.title("시간", p.x, row(.50f), .42f, align = Align.left)
        val jy = row(1.32f); kit.card(p.x, jy, p.w, 1.10f * k, ui.px, Ink.CREAM, round = .8f); ui.title("4시간 건너뛰기", p.x + .4f, jy + .74f * k, .40f, align = Align.left); ui.words("그동안 벌 돈을 지금 받습니다", p.x + .4f, jy + .33f * k, .29f, Ink.TEAL, Align.left); ui.button("건너뛰기", "별 ${Rules.JUMP_STARS}", p.right - 1.3f, jy + .55f * k, 2.2f, .80f * k, Ink.TEAL, on = r.stars >= Rules.JUMP_STARS) { g.jump() }
        val ty = row(1.20f); kit.card(p.x, ty, p.w, 1.10f * k, ui.px, Ink.CREAM, round = .8f); ui.title("2시간 동안 수입 두 배", p.x + .4f, ty + .74f * k, .40f, align = Align.left); ui.words("오늘 ${r.adsLeft}번 남음" + if (r.doubling(g.now) > 1) " · 지금 ${span((r.boost - g.now).toDouble())}" else "", p.x + .4f, ty + .33f * k, .29f, Ink.TEAL, Align.left); ui.button("두 배 받기", if (g.host.trade.free) "받기" else "광고 보기", p.right - 1.3f, ty + .55f * k, 2.2f, .80f * k, Ink.TEAL, on = r.adsLeft > 0) { g.twice() }
    }
    private fun line() {
        val p = page(Words.line(r.line), 13.2f, "도장 ${Rules.stamps(r.line)}개짜리 노선", false); val a = p.x + .3f; val step = (p.w - .6f) / Rules.STATIONS; var y = p.y - .15f; kit.line(a, y, a + step * Rules.STATIONS, y, .08f, Ink.SAND); kit.line(a, y, a + step * r.station, y, .10f, Ink.RED)
        for (k in 0..Rules.STATIONS) { val s = if (k == r.station) .42f else .26f; kit.draw(kit.disc, a + step * k, y, s, s, 0f, if (k <= r.station) Ink.RED else Ink.SAND) }
        ui.words(if (r.terminus) "종점에 닿았습니다" else "다음은 ${Words.stop(r.line, r.station)} · ${span(r.eta)}", p.x, y - .62f, .38f, Ink.TEAL, Align.left); ui.title("탄 승객", p.x, y - 1.35f, .46f, align = Align.left); ui.words("종점까지 함께 갑니다", p.right, y - 1.37f, .32f, Ink.GREY, Align.right); y -= 1.75f
        val rows = 8; val h = (y - p.low - .25f) / rows; val w = p.w / 2
        for (f in Folk.entries) { val i = f.ordinal; val x = p.x + (i % 2) * w; val cy = y - h * (i / 2 + .5f); val n = r.of(f); val pic = "folk$i"; kit.card(x + .04f, cy - h / 2 + .05f, w - .08f, h - .1f, ui.px, if (n > 0) Ink.CREAM else Ink.SAND, if (n > 0) 1f else .35f, round = .6f)
            if (kit.ready(pic)) { val t = kit.picture(pic); val part = .42f; val ph = h - .22f; val pw = ph * t.regionWidth / (t.regionHeight * part); val s = min(1f, 1.05f / pw); kit.batch.setColor(1f, 1f, 1f, if (n > 0) 1f else .35f); kit.batch.draw(t.texture, x + .62f - pw * s / 2, cy - h / 2 + .08f, pw * s, ph * s, t.u, t.v + (t.v2 - t.v) * part, t.u2, t.v) }
            ui.words(Words.name(f) + if (n > 1) " ×$n" else "", x + 1.25f, cy + .22f, .34f, if (n > 0) Ink.NIGHT else Ink.GREY, Align.left, within = w - 1.4f); ui.words(Words.effect(f), x + 1.25f, cy - .24f, .25f, if (n > 0) Ink.LEAF else Ink.GREY, Align.left, within = w - 1.4f) }
    }
    private fun back() {
        val b = g.came ?: run { g.show(Over.NONE); return }; val p = page("쌓인 운임", 5.6f, tab = false); ui.words("${span(b.seconds.toDouble())} 동안 달렸습니다", p.x, p.y - .05f, .40f, Ink.TEAL, Align.left); val shown = b.money * min(1f, g.opened / .9f).let { 1 - (1 - it) * (1 - it) }
        ui.title("${big(shown)}원", p.mid, p.y - 1.55f, 1.25f, Ink.RED, within = p.w); var y = p.y - 2.75f; if (b.stations > 0) { ui.words("역 ${b.stations}곳을 지났습니다", p.mid, y, .40f, Ink.NIGHT); y -= .6f }; if (b.seconds > b.paid) ui.words("한 번에 ${span(b.paid.toDouble())}치까지만 쌓입니다", p.mid, y, .33f, Ink.GREY)
        val w = (p.w - .3f) / 2; ui.button("받기", "받기", p.x + w / 2, p.low + .95f, w, 1.15f, Ink.TEAL) { g.ears.sound("coin"); g.show(Over.NONE) }; ui.button("두 배로", "한 번 더 받기", p.right - w / 2, p.low + .95f, w, 1.15f, small = if (g.host.trade.free) "" else "광고 보기", on = r.adsLeft > 0) { g.ad { r.again(b); g.ears.sound("ready"); g.say("${big(b.money)}원을 더 받았습니다"); g.show(Over.NONE) } }
    }
    private fun greet() {
        val p = page("출근 도장", 4.0f, "${r.visit}일째", false); val w = p.w / 7; val today = (r.visit - 1).coerceAtLeast(0) % 7
        for (k in 0..6) { val x = p.x + w * (k + .5f); val y = p.y - 1.05f; kit.card(x - w / 2 + .05f, y - .85f, w - .1f, 1.7f, ui.px, if (k == today) Ink.LAMP else Ink.CREAM, round = .6f); ui.words("${k + 1}일", x, y + .55f, .29f, Ink.TEAL); ui.fit("star", x, y, .62f, .62f, alpha = if (k < today) .35f else 1f); ui.title("${5 + 5 * k}", x, y - .55f, .32f); if (k < today) ui.fit("stamp", x, y, .8f, .8f) }
        ui.button("받기", "별 ${r.greeting}개 받기", p.mid, p.low + 1.05f, 5.2f, 1.2f, glow = true) { g.greet() }
    }
    private fun boxes() {
        val n = g.boxes.size; val p = page("유실물 상자", if (n > 3) 7.6f else 5.4f, tab = false); val w = p.w / 3
        for ((k, i) in g.boxes.withIndex()) { val a = ((g.opened - .35f - k * .45f) * 3.2f).coerceIn(0f, 1f); val row = k / 3; val inRow = min(3, n - row * 3); val x = p.mid + (k % 3 - (inRow - 1) / 2f) * w; val y = p.y - 1.25f - row * 2.55f; kit.card(x - w / 2 + .08f, y - 1.2f, w - .16f, 2.4f, ui.px, Ink.CREAM, round = .8f)
            if (a <= 0f) ui.fit("i_lost", x, y, 1.4f, 1.4f, turn = 4 * sin(ui.t * 18 + k)) else { if (i in g.fresh) kit.draw(kit.soft, x, y + .25f, 2.6f * a, 2.6f * a, 0f, Ink.LAMP, .7f); ui.fit("lost$i", x, y + .28f, 1.6f * a, 1.45f * a); ui.words(Words.items[i], x, y - .72f, .27f, within = w - .3f); if (i in g.fresh) ui.words("새로 찾음", x, y - 1.0f, .24f, Ink.RED) else ui.words("별 +${Rules.TWICE_STARS}", x, y - 1.0f, .24f, Ink.TEAL) } }
        if (g.opened > .5f + n * .45f) ui.button("넣어 두기", "유실물 선반 보기", p.mid, p.low + .95f, 5.2f, 1.1f, Ink.TEAL) { g.show(Over.LOST) }
    }
    private fun terminus() {
        val p = page("${Words.line(r.line + 1)}으로", 7.2f, tab = false); var y = p.y - .1f; fun part(head: String, s: String) { ui.title(head, p.x, y, .46f, Ink.RED, Align.left); y = ui.text(s, p.x, y - .62f, .38f, p.w, Ink.NIGHT, Align.left) - .28f }
        part("받는 것", "도장 ${Rules.stamps(r.line)}개. 공방에서 오래가는 것을 고치는 데 씁니다."); part("그대로 남는 것", "별, 도장, 공방에서 고친 것, 유실물, 열차 색."); part("두고 가는 것", "돈, 칸과 단계, 보일러, 승객. 새 노선의 요금은 12배가 넘어 금방 앞지릅니다.")
        ui.button("출발", "${Words.line(r.line + 1)} 출발", p.mid, p.low + 1.05f, 5.4f, 1.3f, glow = true) { g.leaveTown() }
    }

    private fun settings() {
        val p = page("설정", 9.9f, g.host.version, false); val e = g.ears; var y = p.y - .35f
        fun row(id: String, name: String, what: String, on: Boolean) { ui.words(name, p.x, y + (if (what.isEmpty()) 0f else .16f), .44f, align = Align.left); if (what.isNotEmpty()) ui.words(what, p.x, y - .30f, .28f, Ink.GREY, Align.left); ui.spot(name, p.x, y - .5f, p.w, 1f) { g.set(id, !on) }; kit.plate(p.right - 1.4f, y - .30f, 1.3f, .6f, .3f, if (on) Ink.LEAF else Ink.SAND); kit.draw(kit.disc, p.right - if (on) .40f else 1.1f, y, .48f, .48f, 0f, Ink.PAPER); y -= 1.12f }
        row("sound", "소리", "", e.sounds); row("music", "음악", "", e.music); row("feel", "진동", "", e.shakes); row("notice", "알림", "급행이 돌아오거나 운임이 가득 찼을 때", g.notices); row("thrift", "절전", "화면을 1초에 30번만 그립니다", g.thrifty); rule(p, y + .55f); y -= .1f
        val w = p.w / 2; fun link(k: Int, s: String, act: () -> Unit) = ui.button(s, s, p.x + w * (k % 2 + .5f), y - (k / 2) * 1.02f, w - .2f, .82f, Ink.SAND, Ink.NIGHT, act = act)
        link(0, "하는 법") { g.show(Over.HOW) }; link(1, "만든 사람들") { g.show(Over.CREDITS) }; link(2, "구매 복원") { g.host.trade.restore() }; link(3, "개인정보 처리방침") { g.host.open(PRIVACY) }; link(4, "처음부터 다시") { g.show(Over.WIPE) }; link(5, "타이틀로") { g.keep(); g.go(Place.TITLE) }
    }
    private fun how() {
        val p = page("하는 법", 10.0f, tab = false); var y = p.y - .1f; fun part(icon: String, head: String, s: String) { ui.fit(icon, p.x + .5f, y - .35f, .9f, .9f); ui.title(head, p.x + 1.25f, y, .44f, align = Align.left); y = ui.text(s, p.x + 1.25f, y - .58f, .34f, p.w - 1.3f, Ink.TEAL, Align.left) - .30f }
        part("i_train", "열차는 혼자 달립니다", "앱을 꺼 두어도 8시간까지 운임이 쌓입니다. 칸을 개조하고 새 칸을 이으면 더 법니다."); part("i_gear", "자리가 중요합니다", "칸마다 좋아하는 자리가 있습니다. 칸을 고르고 앞뒤로 옮겨 자리 배수를 올리세요."); part("whistle", "기적과 별똥별", "기적이 울리는 동안 수입이 세 배입니다. 하늘에 별똥별이 지나가면 누르세요."); part("i_bell", "역과 종점", "역마다 승객을 한 명 고릅니다. 열 번째 역이 종점이고, 도장을 받아 다음 노선으로 떠납니다."); part("i_express", "급행", "자리를 비우기 전에 보내 두면 유실물을 싣고 돌아옵니다. 선반 한 줄을 채우면 효과가 붙습니다.")
    }
    private fun credits() { val p = page("만든 사람들", 4.7f, tab = false); var y = p.y - .2f; for ((a, b) in listOf("기획·제작" to "EL Studio", "그림" to "이미지 생성 도구로 그리고 다듬음", "소리·음악" to "EL Studio", "글꼴" to "함렛, 프리텐다드 (SIL OFL 1.1)", "엔진" to "libGDX (Apache 2.0)")) { ui.words(a, p.x, y, .36f, Ink.TEAL, Align.left); ui.words(b, p.x + 2.5f, y, .38f, align = Align.left, within = p.w - 2.5f); y -= .95f } }
    private fun wipe() { val p = page("처음부터 다시", 3.5f, tab = false); ui.text("열차와 돈, 공방, 유실물이 모두 지워지고 되돌릴 수 없습니다. 별과 열차 색, 산 것은 남습니다.", p.x, p.y - .1f, .40f, p.w, align = Align.left); val w = (p.w - .3f) / 2; ui.button("그만두기", "그만두기", p.x + w / 2, p.low + .95f, w, 1.1f, Ink.TEAL) { g.show(Over.SETTINGS) }; ui.button("지우기", "지우기", p.right - w / 2, p.low + .95f, w, 1.1f) { g.wipe() } }
}
