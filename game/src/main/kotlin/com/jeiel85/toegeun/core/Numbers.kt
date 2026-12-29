package com.jeiel85.toegeun.core

import kotlin.math.ceil
import kotlin.math.floor

private val BIG = listOf("", "만", "억", "조", "경", "해", "자", "양", "구", "간", "정", "재", "극", "항하사", "아승기", "나유타", "불가사의", "무량대수")

/** An amount of money as it is said in Korean: 9,870 · 1.23만 · 45.6억 · 789조. Past the last word that exists, that word is counted. */
fun big(x: Double): String {
    if (!x.isFinite()) return "∞"
    if (x < 10_000) return whole(floor(x + 1e-9).toLong())
    var v = x; var k = 0; while (v >= 10_000 && k < BIG.size - 1) { v /= 10_000; k++ }
    if (v >= 1e12) return "%.2e".format(java.util.Locale.ROOT, v) + BIG[k]
    if (v >= 1000) return whole(floor(v).toLong()) + BIG[k]
    // (Cut off, never rounded up: what is written must be there.)
    val places = if (v >= 100) 0 else if (v >= 10) 1 else 2; val f = if (places == 2) 100 else if (places == 1) 10 else 1; val n = floor(v * f + 1e-6).toLong()
    if (places == 0) return "$n${BIG[k]}"
    val rest = (n % f).toString().padStart(places, '0').trimEnd('0'); return "${n / f}${if (rest.isEmpty()) "" else ".$rest"}${BIG[k]}"
}
/** A price. Small ones are rounded up, so that whoever has as much as is written can pay it. */
fun cost(x: Double): String = if (x < 10_000) whole(ceil(x - 1e-9).toLong()) else big(x)
/** A whole number with a comma before every third digit from the end. */
fun whole(n: Long): String { val t = n.toString(); val first = if (n < 0) 1 else 0; if (t.length - first < 4) return t; return buildString { for (i in t.indices) { if (i > first && (t.length - i) % 3 == 0) append(','); append(t[i]) } } }
/** A length of time: 45초 · 12분 · 3시간 20분 · 2일 5시간. */
fun span(seconds: Double): String {
    val s = ceil(seconds).toLong().coerceAtLeast(0)
    return when {
        s < 60 -> "${s}초"
        s < 3600 -> "${s / 60}분" + (if (s < 600 && s % 60 > 0) " ${s % 60}초" else "")
        s < 86_400 -> "${s / 3600}시간" + (if (s % 3600 >= 60) " ${s % 3600 / 60}분" else "")
        s < 86_400 * 100 -> "${s / 86_400}일" + (if (s % 86_400 >= 3600) " ${s % 86_400 / 3600}시간" else "")
        else -> "100일 넘게"
    }
}
