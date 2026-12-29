package com.jeiel85.toegeun.view

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import com.jeiel85.toegeun.core.Craft
import com.jeiel85.toegeun.core.Order
import com.jeiel85.toegeun.core.Rules
import com.jeiel85.toegeun.core.Tally
import com.jeiel85.toegeun.core.big
import com.jeiel85.toegeun.core.cost
import com.jeiel85.toegeun.core.span
import com.jeiel85.toegeun.core.whole
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What lies over the land while the train runs: the money, the way to the next station, the card of the carriage in the middle, and the tabs. */
internal class Hud(private val g: Game) {
    companion object { const val NEAR = .72f; const val NAV = 1.5f; const val CARD = 3.05f }
    private val ui get() = g.ui; private val kit get() = g.kit; private val r get() = g.r
    private val shade = Color(Ink.DEEP).also { it.a = .75f }
    private var shift = 0f
    var rail = 8f; private set
    fun fit() { rail = (ui.h * .405f).coerceIn(ui.low + NAV + CARD + 2.0f, ui.low + NAV + CARD + 4.3f) }

    fun draw() {
        if (g.view) { ui.words("아무 데나 누르면 돌아갑니다", ui.w / 2, ui.low + .6f, .36f, Ink.PAPER, alpha = (3f - g.opened).coerceIn(0f, 1f) * .8f, shade = shade); return }
        kit.draw(kit.fade, ui.w / 2, ui.h - 1.9f, ui.w, 3.8f, 0f, Ink.DEEP, .62f); top(); side()
        val x = ui.w / 2; val base = ui.low + NAV + .12f
        if (r.doors > 0) choice(x, base) else if (r.terminus) end(x, base) else { val i = g.pick; if (i < 0) engine(x, base) else car(x, base, i); coupling(x, base + CARD) }
        nav(Over.NONE); if (g.over == Over.NONE) hint(base)
    }

    private fun top() {
        val y = ui.high - .72f; val money = big(g.shownMoney); val wide = ui.title(money, .35f, y, 1.0f, Ink.PAPER, Align.left, shade = shade); ui.title("원", .35f + wide + .14f, y - .10f, .50f, Ink.LAMP, Align.left, shade = shade)
        val on = r.hornLeft > 0; var x = .38f + ui.words("1초에 ${big(r.income(g.hour, g.now))}원", .38f, y - .78f, .40f, if (on) Ink.LAMP else Ink.PAPER, Align.left, shade = shade) + .3f
        if (on) x += ui.words("기적 ×${Words.number(r.times)}", x, y - .78f, .40f, Ink.LAMP, Align.left, shade = shade) + .3f
        if (r.doubling(g.now) > 1) ui.words("두 배 ${span((r.boost - g.now).toDouble())}", x, y - .78f, .40f, Ink.LAMP, Align.left, shade = shade)
        val n = whole(r.stars.toLong()); val w = kit.width(n, .52f, ui.px, true) + 1.15f; val p = ui.spot("별", ui.w - w - .3f, y - .40f, w, .8f) { g.show(Over.SHOP) }
        kit.card(ui.w - w - .3f, y - .40f, w, .8f, ui.px, Color(Ink.NIGHT).lerp(Ink.TEAL, p * .6f), .82f, round = .8f); ui.stars(n, ui.w - w - .12f, y, .62f, Ink.PAPER)
        // The line: ten stations, and the train between two of them.
        val ly = y - 1.72f; val from = 1.95f; val to = ui.w - .55f; val step = (to - from) / Rules.STATIONS; val q = ui.spot("노선", .2f, ly - .62f, ui.w - .4f, 1.15f) { g.show(Over.LINE) }
        ui.title(Words.line(r.line), .38f, ly - .02f, .50f, Color(Ink.PAPER).lerp(Ink.LAMP, q), Align.left, shade = shade); kit.line(from, ly + .14f, to, ly + .14f, .07f, Ink.MIST, .55f)
        val at = from + step * (r.station + if (r.terminus) 0f else (r.way / r.leg).toFloat()).coerceAtMost(Rules.STATIONS.toFloat()); kit.line(from, ly + .14f, at, ly + .14f, .09f, Ink.LAMP)
        for (k in 0..Rules.STATIONS) { val s = if (k == Rules.STATIONS) .30f else .19f; kit.draw(kit.disc, from + step * k, ly + .14f, s + .07f, s + .07f, 0f, Ink.DEEP, .8f); kit.draw(kit.disc, from + step * k, ly + .14f, s, s, 0f, if (k <= r.station) Ink.LAMP else Ink.MIST) }
        kit.draw(kit.soft, at, ly + .14f, .9f, .9f, 0f, Ink.LAMP, .5f + .2f * sin(ui.t * 3)); kit.plate(at - .19f, ly + .04f, .38f, .22f, .08f, Ink.RED)
        ui.words(if (r.terminus) "${Words.name(r.land)} 종점" else "${Words.name(r.land)} · ${Words.stop(r.line, r.station)}까지 ${span(r.eta)}", from, ly - .30f, .34f, Ink.PAPER, Align.left, shade = shade, within = ui.w - from - .3f)
        // The goal in hand.
        val gy = ly - 1.18f; val goal = r.goals.firstOrNull(r::reached) ?: r.goals.firstOrNull() ?: return; val have = min(goal.have(r), goal.need); val got = have >= goal.need; val s = Words.goal(goal); val gw = min(if (ui.h < 20.5f) ui.w - 3.75f else 6.9f, kit.width(s, .36f, ui.px) + 2.3f)
        if (got) { kit.draw(kit.soft, .3f + gw / 2, gy, gw * 1.3f, 1.9f, 0f, Ink.LAMP, .55f + .25f * sin(ui.t * 4)); ui.spot("목표", .3f, gy - .42f, gw, .84f) { g.reward(goal) } }
        ui.paper(.3f, gy - .40f, gw, .80f, if (got) Ink.RED else Ink.PAPER, null, if (got) 1f else .90f); ui.words(s, .52f, gy, .36f, if (got) Ink.PAPER else Ink.NIGHT, Align.left, within = gw - 2f)
        if (got) ui.stars("${goal.stars}", .3f + gw - 1.15f, gy, .50f, Ink.PAPER) else ui.words("${whole(have.toLong())}/${whole(goal.need.toLong())}", .3f + gw - .22f, gy, .32f, Ink.TEAL, Align.right)
    }

    private fun side() {
        // (On a short screen the three lie side by side, to keep the sky and the roofs free.)
        val short = ui.h < 20.5f; val size = if (short) .43f else .46f
        fun at(k: Int): Pair<Float, Float> { return if (short) Pair(ui.w - .70f - (2 - k) * 1.0f, ui.high - 3.62f) else Pair(ui.w - .80f, ui.high - 3.60f - k * 1.15f) }
        at(0).let { (x, y) -> ui.round("설정", "i_gear", x, y, size) { g.show(Over.SETTINGS) } }; at(1).let { (x, y) -> ui.round("업무 화면", "i_sheet", x, y, size) { g.go(Place.DESK) } }; at(2).let { (x, y) -> ui.round("풍경", "i_far", x, y, size) { g.scenic(true) } }
        if (r.doors > 0) return
        // The whistle: a ring fills while it rests.
        val low = ui.low + NAV + CARD + 1.12f; val rest = r.hornRest / Rules.HORN_REST; val on = r.hornLeft > 0; val can = rest <= 0f; val hx = ui.w - 1.05f
        if (can || on) kit.draw(kit.soft, hx, low, 3.3f, 3.3f, 0f, Ink.LAMP, .40f + .2f * sin(ui.t * if (on) 11f else 3.2f))
        val p = ui.spot("기적", hx - .8f, low - .8f, 1.6f, 1.6f) { g.horn() }; val k = 1.52f * (1 - p * .08f); kit.draw(kit.disc, hx, low - .09f, k, k, 0f, Ink.DEEP, .6f); kit.draw(kit.disc, hx, low, k, k, 0f, if (can || on) Ink.RED else Color(Ink.NIGHT).lerp(Ink.TEAL, .35f)); kit.draw(kit.ring, hx, low, k * .97f, k * .97f, 0f, Ink.LAMP, if (can) 1f else .3f)
        if (can || on) ui.fit("whistle", hx, low, .95f, .95f) else { ui.fit("whistle", hx, low, .9f, .9f, alpha = .35f); ui.title("${r.hornRest.toInt() + 1}", hx, low, .50f, Ink.PAPER) }
        // Double fares.
        val two = r.doubling(g.now) > 1; val full = r.boost - g.now > Rules.BOOST_MOST - Rules.BOOST / 2; if (r.tally(Tally.LEVELS) >= 20 && r.adsLeft > 0 && !full) { val ax = 1.05f; val q = ui.spot("두 배", ax - .8f, low - .8f, 1.6f, 1.6f) { g.twice() }; val z = 1.42f * (1 - q * .08f); kit.draw(kit.disc, ax, low - .09f, z, z, 0f, Ink.DEEP, .6f); kit.draw(kit.disc, ax, low, z, z, 0f, if (two) Ink.SAND else Ink.PAPER); if (!g.host.trade.free) ui.fit("i_ad", ax, low + .27f, .52f, .52f); ui.title("×2", ax, low - if (g.host.trade.free) 0f else .20f, if (g.host.trade.free) .62f else .44f, Ink.RED); ui.words("2시간", ax, low - .47f, .22f, Ink.TEAL) }
    }

    private fun body(x: Float, y: Float, tall: Float = CARD): Float { val wide = min(ui.w - .4f, 11f); ui.paper(x - wide / 2, y, wide, tall); return x - wide / 2 }
    /** How many at once. (Not in the first minute: there is no use for it yet, and the first hint stands there.) */
    private fun times(x: Float, y: Float) { if (r.line == 0 && r.train.size == 1 && r.level[0] < 5) return; for ((k, n) in listOf(1 to "×1", 10 to "×10", 0 to "최대").withIndex()) { val cx = x + (k - 1) * 1.0f; val on = g.many == n.first; val p = ui.spot(n.second, cx - .48f, y - .30f, .96f, .60f) { g.many = n.first }; kit.card(cx - .46f, y - .27f, .92f, .54f, ui.px, if (on) Ink.TEAL else Ink.SAND, if (on) 1f else .6f + .4f * p, round = .55f); ui.words(n.second, cx, y, .32f, if (on) Ink.PAPER else Ink.NIGHT) } }
    private fun car(x: Float, y: Float, i: Int) {
        val c = r.train[i]; val l = r.level[c.ordinal]; val left = body(x, y) + .38f; val right = 2 * x - left; val m = Order.of(r.train)[i]
        val w = ui.title(Words.name(c), left, y + 2.52f, .62f, Ink.NIGHT, Align.left); ui.words("${l}단계", left + w + .18f, y + 2.47f, .36f, Ink.TEAL, Align.left)
        ui.words(Words.rule(c), left, y + 1.93f, .34f, Ink.GREY, Align.left, within = right - left - 3.5f)
        val next = Rules.nextMark(l); val was = Rules.MARKS.lastOrNull { it <= l } ?: 0; val span = right - left - 3.6f; ui.bar(left, y + 1.34f, span, .20f, (l - was) / (next - was).toFloat(), Ink.LAMP); ui.words("${next}단계에 수입 두 배", left, y + 1.10f, .29f, Ink.TEAL, Align.left)
        // Its place.
        val color = if (m > 1.001) Ink.LEAF else if (m < .999) Ink.RUST else Ink.GREY; ui.round("앞으로", "", left + .34f, y + .50f, .33f, if (i > 0) Ink.TEAL else Ink.SAND) { g.shift(-1) }; kit.draw(kit.tri, left + .30f, y + .50f, .26f, .30f, 180f, Ink.PAPER); val mw = 1.75f; kit.card(left + .80f, y + .22f, mw, .56f, ui.px, color, 1f, round = .5f); ui.words("자리 ×${Words.number(m)}", left + .80f + mw / 2, y + .50f, .34f, Ink.PAPER, within = mw - .2f)
        ui.round("뒤로", "", left + 3.0f, y + .50f, .33f, if (i < r.train.size - 1) Ink.TEAL else Ink.SAND) { g.shift(1) }; kit.draw(kit.tri, left + 3.04f, y + .50f, .26f, .30f, 0f, Ink.PAPER)
        ui.words("${big(r.fares(g.hour)[i])}/초", left + 3.50f, y + .50f, .36f, Ink.NIGHT, Align.left, within = span - 3.5f)
        times(right - 1.52f, y + 2.52f); val (n, p) = g.price(c); val can = p <= r.money; ui.button("개조", if (n > 1) "개조 +$n" else "개조", right - 1.52f, y + 1.18f, 3.0f, 1.72f, small = "${cost(p)}원", on = can, again = true) { g.raise(i) }
    }
    private fun engine(x: Float, y: Float) {
        val left = body(x, y) + .38f; val right = 2 * x - left; val span = right - left - 3.6f; val w = ui.title("기관차", left, y + 2.52f, .62f, Ink.NIGHT, Align.left); ui.words("보일러 ${r.engine}단계", left + w + .18f, y + 2.47f, .36f, Ink.TEAL, Align.left)
        ui.words("빨라지면 다음 역에 일찍 닿습니다", left, y + 1.93f, .34f, Ink.GREY, Align.left, within = span); ui.bar(left, y + 1.34f, span, .20f, (r.way / r.leg).toFloat(), Ink.LAMP); ui.words("${Words.stop(r.line, r.station)}까지 ${span(r.eta)}", left, y + 1.10f, .29f, Ink.TEAL, Align.left)
        if (r.has(Craft.PLANNER) > 0) ui.button("정렬", "배차 정렬", left + 1.15f, y + .50f, 2.3f, .66f, Ink.TEAL) { g.arrange() } else ui.words("속도 ×${Words.number(r.speed)}", left, y + .50f, .36f, Ink.NIGHT, Align.left)
        if (r.has(Craft.PILOT) > 0) ui.button("부기관사", if (r.pilots) "부기관사 켜짐" else "부기관사 꺼짐", right - 1.52f, y + 2.52f, 3.0f, .60f, if (r.pilots) Ink.LEAF else Ink.GREY) { r.pilots = !r.pilots }
        val p = r.tuningPrice; ui.button("보일러", "보일러 손보기", right - 1.52f, y + 1.18f, 3.0f, 1.72f, small = "${cost(p)}원", on = p <= r.money, again = true) { g.tune() }
    }
    /** The carriage that can be bought next. */
    private fun coupling(x: Float, y: Float) {
        val c = r.coming ?: return; val p = r.price(c); val can = p <= r.money; val wide = min(5.3f, ui.w - 4.5f); val part = (r.money / p).toFloat().coerceIn(0f, 1f); val cy = y + .88f
        if (can) { ui.button("새 칸", "${Words.name(c)} 연결", x, cy, wide, 1.18f, Ink.LAMP, Ink.NIGHT, "${cost(p)}원", glow = true) { g.couple() }; return }
        kit.card(x - wide / 2, cy - .46f, wide, .92f, ui.px, Ink.NIGHT, .80f, round = .8f); ui.words("다음 칸 · ${Words.name(c)}", x - wide / 2 + .3f, cy + .13f, .34f, Ink.PAPER, Align.left, within = wide * .58f); ui.words("${cost(p)}원", x + wide / 2 - .3f, cy + .13f, .34f, Ink.LAMP, Align.right, within = wide * .36f); ui.bar(x - wide / 2 + .3f, cy - .28f, wide - .6f, .14f, part, Ink.LAMP, Color(Ink.TEAL))
    }
    /** At a station: who gets on. */
    private fun choice(x: Float, y: Float) {
        val wide = min(ui.w - .4f, 11f); val left = x - wide / 2; val n = r.choice.size; val gap = .16f; val w = (wide - gap * (n - 1)) / n; val tall = 4.15f; val lift = (1 - min(1f, g.scene.stood * 1.2f)) * 6f
        val name = Words.stop(r.line, (r.station - r.doors).coerceAtLeast(0)); ui.title(name, left + .15f, y + tall + .50f - lift, .56f, Ink.PAPER, Align.left, shade = shade); ui.words("태울 승객을 고르세요", left + .25f + kit.width(name, .56f, ui.px, true), y + tall + .46f - lift, .36f, Ink.PAPER, Align.left, shade = shade)
        val ow = 1.75f; ui.button("다른 승객", "다시", x + wide / 2 - ow / 2, y + tall + .50f - lift, ow, .66f, Ink.NIGHT) { g.others() }; ui.stars("${Rules.AGAIN_STARS}", x + wide / 2 - 2.75f, y + tall + .50f - lift, .46f, Ink.PAPER, shade)
        for ((k, f) in r.choice.withIndex()) {
            val cx = left + k * (w + gap); val p = ui.spot("승객$k", cx, y - lift, w, tall) { if (g.scene.stood > .5f) g.take(f) }; val dy = -p * .08f - lift
            ui.paper(cx, y + dy, w, tall, Color(Ink.PAPER).lerp(Ink.LAMP, p * .5f)); val pic = "folk${f.ordinal}"
            if (kit.ready(pic)) { val t = kit.picture(pic); val part = .62f; val ph = 2.0f; val pw = ph * t.regionWidth / (t.regionHeight * part); kit.batch.setColor(1f, 1f, 1f, 1f); kit.batch.draw(t.texture, cx + w / 2 - pw / 2, y + dy + 1.92f, pw, ph, t.u, t.v + (t.v2 - t.v) * part, t.u2, t.v); kit.line(cx + .2f, y + dy + 1.90f, cx + w - .2f, y + dy + 1.90f, .04f, Ink.TEAL, .5f) }
            ui.title(Words.name(f), cx + w / 2, y + dy + 1.55f, .42f, Ink.NIGHT, within = w - .3f); ui.text(Words.effect(f), cx + w / 2, y + dy + 1.03f, .31f, w - .35f, Ink.TEAL); if (r.of(f) > 0) { kit.card(cx + w - .95f, y + dy + tall - .62f, .80f, .46f, ui.px, Ink.LEAF, round = .45f); ui.words("${r.of(f)}명 탐", cx + w - .55f, y + dy + tall - .39f, .24f, Ink.PAPER) }
        }
    }
    private fun end(x: Float, y: Float) {
        val left = body(x, y) + .38f; val right = 2 * x - left; ui.title("종점에 닿았습니다", left, y + 2.45f, .62f, Ink.NIGHT, Align.left); ui.text("다음 노선은 요금이 훨씬 비쌉니다. 도장을 받고 새 열차로 떠납니다.", left, y + 1.75f, .35f, right - left - 3.6f, Ink.TEAL, Align.left)
        ui.button("다음 노선", Words.line(r.line + 1), right - 1.52f, y + 1.5f, 3.0f, 2.0f, small = "도장 ${Rules.stamps(r.line)}개", glow = true) { g.show(Over.TERMINUS) }
    }

    fun nav(at: Over) {
        val y = ui.low; val tall = NAV; kit.box(0f, 0f, ui.w, y + tall - .06f, Ink.NIGHT); kit.box(0f, y + tall - .10f, ui.w, .05f, Ink.LAMP, .8f); val tabs = listOf(Triple("열차", "i_train", Over.NONE), Triple("급행", "i_express", Over.EXPRESS), Triple("공방", "i_craft", Over.CRAFT), Triple("유실물", "i_lost", Over.LOST), Triple("상점", "i_shop", Over.SHOP))
        val all = min(ui.w, 12f); val w = all / 5; val left = (ui.w - all) / 2
        for ((k, tab) in tabs.withIndex()) {
            val cx = left + w * (k + .5f); val on = tab.third == at; val p = ui.spot(tab.first, cx - w / 2, y, w, tall) { g.show(tab.third) }; if (on) kit.card(cx - w / 2 + .10f, y + .06f, w - .2f, tall - .22f, ui.px, Ink.TEAL, .9f, round = .7f)
            ui.fit(tab.second, cx, y + .86f - p * .04f, .82f * (1 + (if (on) .10f else 0f) - p * .08f), .82f * (1 + (if (on) .10f else 0f) - p * .08f), alpha = if (on) 1f else .88f); ui.words(tab.first, cx, y + .26f, .30f, if (on) Ink.LAMP else Ink.PAPER)
            val dot = when (tab.third) { Over.EXPRESS -> r.arrived(g.now) || (r.express == null && r.tally(Tally.STATIONS) > 0); Over.CRAFT -> Craft.entries.any { r.has(it) < it.most && r.stamps >= it.price(r.has(it)) }; else -> false }; if (dot) { kit.draw(kit.disc, cx + .46f, y + 1.22f, .28f, .28f, 0f, Ink.NIGHT); kit.draw(kit.disc, cx + .46f, y + 1.22f, .20f, .20f, 0f, Ink.RED) }
        }
    }
    /** The first things to do, shown where they are done, until they were done once. */
    private fun hint(base: Float) {
        if (r.line > 0 || r.doors > 0 || r.terminus) return; val first = r.coming; val x = ui.w / 2
        val (s, hx, hy) = when {
            r.tally(Tally.TAPS) < 3 -> Triple("칸을 눌러 운임을 받으세요", g.scene.toScreen(g.spotOf(0), 0f).first, rail + 3.2f)
            r.level[0] < 4 && g.pick == 0 && r.money >= g.price(r.train[0]).second -> Triple("칸을 개조하면 더 법니다", min(ui.w, x + 5.5f) - 2.1f, base + 2.1f)
            r.train.size == 1 && first != null && r.money >= r.price(first) -> Triple("새 칸을 연결하세요", x, base + CARD + 1.5f)
            r.train.size >= 3 && r.tally(Tally.MOVES) == 0 && g.pick >= 0 -> Triple("칸은 자리에 따라 버는 돈이 다릅니다", x - 1.2f, base + 1.0f)
            else -> return
        }
        val w = kit.width(s, .38f, ui.px) + .6f; val b = .12f * abs(sin(ui.t * 3.4f)); val cx = hx.coerceIn(w / 2 + .15f, ui.w - w / 2 - .15f); kit.card(cx - w / 2, hy + .30f + b, w, .72f, ui.px, Ink.LAMP, round = .7f); kit.draw(kit.dot, hx.coerceIn(cx - w / 2 + .3f, cx + w / 2 - .3f), hy + .32f + b, .26f, .26f, 45f, Ink.LAMP); ui.words(s, cx, hy + .66f + b, .38f, Ink.NIGHT)
    }
    /** A line of news. */
    fun word() { if (g.wordFor <= 0f || g.word.isEmpty()) return; val a = min(1f, min(g.wordFor * 3, (2.6f - g.wordFor) * 7)); val s = g.word; val size = .38f; val w = min(ui.w - .5f, kit.width(s, size, ui.px) + .8f); val y = max(ui.high - 5.4f, rail + Scene.SHORE + .5f); kit.card(ui.w / 2 - w / 2, y - .42f, w, .84f, ui.px, Ink.NIGHT, .92f * a, round = .8f); ui.words(s, ui.w / 2, y, size, Ink.PAPER, alpha = a, within = w - .5f) }
}
