package com.jeiel85.toegeun.view

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Align
import com.jeiel85.toegeun.core.Order
import com.jeiel85.toegeun.core.big
import com.jeiel85.toegeun.core.cost
import com.jeiel85.toegeun.core.span
import kotlin.math.min

/** The same railway as a table of figures, for playing at a desk: from two steps away it is a budget sheet. Everything in it works. */
internal class Desk(private val g: Game) {
    private val GRID = Color.valueOf("D4D7DB"); private val HEAD = Color.valueOf("EEF0F2"); private val TEXT = Color.valueOf("30343A"); private val PALE = Color.valueOf("7A818A"); private val PICK = Color.valueOf("3B6EA8"); private val BAR = Color.valueOf("44546A")
    fun draw() {
        val ui = g.ui; val kit = g.kit; val r = g.r; val w = ui.w; kit.box(0f, 0f, w, ui.h, Color.WHITE); var y = ui.high
        fun cell(s: String, x: Float, wide: Float, cy: Float, right: Boolean = true, color: Color = TEXT, size: Float = .32f) = ui.words(s, if (right) x + wide - .12f else x + .12f, cy, size, color, if (right) Align.right else Align.left, within = wide - .2f)
        kit.box(0f, y - .85f, w, ui.h - y + .85f, BAR); ui.words("4분기_예산정산_최종(수정).표", .3f, y - .42f, .36f, Color.WHITE, Align.left); ui.link("닫기", "닫기", w - .75f, y - .42f, .36f, Color.WHITE) { g.go(Place.PLAY) }; y -= .85f
        kit.box(0f, y - .7f, w, .7f, HEAD); var x = .3f; for (m in listOf("파일", "홈", "삽입", "수식", "데이터", "검토", "보기")) x += ui.words(m, x, y - .35f, .30f, if (m == "홈") PICK else PALE, Align.left) + .38f; y -= .7f
        kit.box(0f, y - .03f, w, .03f, GRID); cell("B2", 0f, 1.0f, y - .36f, false, PALE); kit.box(1.0f, y - .7f, .03f, .7f, GRID); cell("=합계(잔액)   ${big(r.money)}", 1.05f, w - 1.1f, y - .36f, false); y -= .72f; kit.box(0f, y, w, .03f, GRID)
        // Columns: number, item, grade, a second, rate, and the cell that pays.
        val cols = floatArrayOf(0f, .55f, 2.75f, 4.05f, 5.95f, 7.35f, 10f).map { it * w / 10 }; val n = r.train.size + 4 + 7; val high = min(.86f, (y - ui.low - 1.2f) / (n + 1)); var line = 1
        fun row(vararg s: String, head: Boolean = false, id: String = "", on: Boolean = false, act: () -> Unit = {}) {
            val cy = y - high / 2; if (head) kit.box(0f, y - high, w, high, HEAD) else kit.box(0f, y - high, cols[1], high, HEAD)
            if (id.isNotEmpty()) { val p = ui.spot(id, cols[5], y - high, w - cols[5], high, true, act); if (on) kit.box(cols[5], y - high, w - cols[5], high, Color.valueOf("E3F0E4")); if (p > 0f) for ((bx, by, bw, bh) in listOf(listOf(cols[5], y - high, w - cols[5], .06f), listOf(cols[5], y - .06f, w - cols[5], .06f), listOf(cols[5], y - high, .06f, high), listOf(w - .06f, y - high, .06f, high))) kit.box(bx, by, bw, bh, PICK) }
            cell(if (head) "" else "${line++}", cols[0], cols[1], cy, color = PALE, size = .26f); for ((k, v) in s.withIndex()) if (v.isNotEmpty()) cell(v, cols[k + 1], cols[k + 2] - cols[k + 1], cy, k > 0, if (head) PALE else if (k == 4 && !on && id.isNotEmpty()) PALE else TEXT, if (head) .28f else .32f)
            y -= high; kit.box(0f, y, w, .02f, GRID)
        }
        val top = y; row("항목", "등급", "초당", "조정률", "승인 금액", head = true); val f = r.fares(g.hour); val m = Order.of(r.train)
        for ((i, c) in r.train.withIndex()) { val p = r.price(c); row(Words.name(c), "${r.level[c.ordinal]}", big(f[i]), "${Math.round(m[i] * 100)}%", cost(p), id = "승인$i", on = p <= r.money) { if (r.buy(c)) g.ears.sound("button", .25f) } }
        r.coming?.let { c -> val p = r.price(c); row("신규 ${Words.name(c)}", "0", big(c.fare), "", cost(p), id = "신규", on = p <= r.money) { g.couple() } }
        val p = r.tuningPrice; row("설비 보수", "${r.engine}", "", "${Math.round(r.speed * 100)}%", cost(p), id = "보수", on = p <= r.money && !r.terminus) { r.tune() }
        row("합계", "", big(r.income(g.hour, g.now)), "${Math.round(r.times * r.doubling(g.now) * 100)}%", if (r.hornRest > 0f) "대기 ${r.hornRest.toInt() + 1}초" else "특근 신청", id = "특근", on = r.hornRest <= 0f) { if (r.horn()) g.ears.sound("button", .4f) }
        val e = r.express; row("외근", "", "", "", if (e == null) "신청" else if (r.arrived(g.now)) "복귀" else span((r.expressBack - g.now).toDouble()), id = "외근", on = e == null || r.arrived(g.now)) { if (e == null) g.send(com.jeiel85.toegeun.core.Express.LUNCH) else if (r.arrived(g.now)) g.open() }
        if (r.doors > 0) for ((k, who) in r.choice.withIndex()) row("충원 ${k + 1}안", "", "", "", Words.name(who), id = "충원$k", on = true) { g.take(who) } else row("마감", "", "", "", if (r.terminus) "종점" else span(r.eta))
        while (y - high > ui.low + .7f) row(""); for (k in 1..5) kit.box(cols[k], y, .02f, top - y, GRID)
        kit.box(0f, 0f, w, ui.low + .7f, HEAD); kit.card(.5f, ui.low + .12f, 1.7f, .5f, ui.px, Color.WHITE, round = .3f); ui.words("4분기", 1.35f, ui.low + .37f, .30f, PICK); ui.words("3분기", 2.95f, ui.low + .37f, .30f, PALE); ui.words("준비", w - .8f, ui.low + .37f, .28f, PALE)
    }
}
