package com.jeiel85.toegeun.core

/** Players made of rules, to see how long things take: ./gradlew :game:balance */
object Bots {
    /** Buys the one thing that pays for itself soonest, if there is money for it. An engine counts by the time it saves. */
    fun buyBest(r: Railway, hour: Int): Boolean {
        val now = r.rate(hour); var best: Car? = null; var least = Double.MAX_VALUE
        for (c in Car.entries) {
            if (r.level[c.ordinal] == 0 && c != r.coming) continue
            val cost = r.price(c); val l = r.level[c.ordinal]
            // (To the next doubling, if that is near.)
            val far = (Rules.nextMark(l) - l).coerceAtMost(12); val more = if (l == 0) c.fare * now / r.train.sumOf { it.fare * r.level[it.ordinal] * Math.pow(2.0, Rules.doubled(r.level[it.ordinal]).toDouble()) } else r.plain(c) * ((l + far.toDouble()) / l * (if (Rules.nextMark(l) - l <= 12) 2 else 1) - 1) / far * now / r.train.sumOf(r::plain)
            val pay = cost / more; if (pay < least) { least = pay; best = c }
        }
        // An engine pays when it costs less than a quarter of what is earned until the next station.
        if (!r.terminus && r.tuningPrice < r.money && r.tuningPrice < now * r.eta * .25) return r.tune()
        val c = best ?: return false; return r.buy(c)
    }

    class Report(val cars: List<Double>, val lines: List<Double>, val stations: List<Double>, val looks: Int, val seconds: Double)
    /** `day`: at which hours the game is opened, and for how many seconds. `clever`: keeps the train in its best order. */
    fun play(seed: Int, days: Int, day: List<Pair<Double, Int>>, first: Int, clever: Boolean, ads: Boolean): Report {
        val r = Railway(seed); val dice = kotlin.random.Random(seed); val zero = 1_798_502_400L; fun hour(t: Long) = ((t / 3600) % 24).toInt()
        val cars = DoubleArray(12) { -1.0 }; val lines = ArrayList<Double>(); val stations = ArrayList<Double>(); var looks = 0; var played = 0.0
        fun look(at: Long, length: Int) {
            looks++; played += length; r.dawn(at / 86_400); r.greet(); val b = r.back(at, ::hour); if (b != null && ads && r.adsLeft > 0 && b.seconds > 1800) { r.watched(); r.again(b) }
            if (r.arrived(at)) r.unpack(at)
            var t = 0; while (t < length) {
                val now = at + t; val h = hour(now)
                if (ads && r.adsLeft > 0 && r.boost < now) { r.watched(); r.twice(now) }
                if (t % 4 == 0) r.tap(dice.nextInt(r.train.size), h)
                if (r.hornRest <= 0f) r.horn()
                if (t % 110 == 60) r.wish(h, now)
                if (t % 2 == 0) { var k = 0; while (k++ < 12 && buyBest(r, h)) Unit }
                while (r.doors > 0) r.board(r.choice.maxBy { f -> when (f) { Folk.MOLE -> 9; Folk.HIPPO, Folk.BEAR -> 7; Folk.RABBIT -> 6; Folk.TURTLE -> 8; Folk.SLOTH, Folk.DEER -> 5; else -> 3 } })
                r.goals.forEach { r.reward(it) }
                if (clever && t % 30 == 20) { val best = r.suggest(h); if (best != r.train) { for (i in best.indices) { val j = r.train.indexOf(best[i]); if (i != j) r.move(j, i) } } }
                for (i in r.train.indices) if (cars[r.train[i].ordinal] < 0) cars[r.train[i].ordinal] = (now - zero) / 3600.0
                if (r.terminus) { lines += (now - zero) / 86_400.0; r.depart(); var more = true; while (more) more = Craft.entries.filter { r.has(it) < it.most }.sortedBy { it.price(r.has(it)) }.any { r.buy(it) } }
                val before = r.tally(Tally.STATIONS); r.step(1f, h, now); if (r.tally(Tally.STATIONS) > before && stations.size < 10) stations += (now - zero) / 3600.0; t++
            }
            if (r.express == null) r.send(if (hour(at) in 7..9) Express.SHIFT else Express.HALF, at + length)
        }
        look(zero + 8 * 3600, first)
        for (d in 0 until days) for ((h, s) in day) { val at = zero + d * 86_400L + (h * 3600).toLong(); if (at > r.last) look(at, s) }
        return Report(cars.toList(), lines, stations, looks, played)
    }
}

fun main() {
    val worker = listOf(8.3 to 60, 12.6 to 120, 15.5 to 45, 18.6 to 180, 22.8 to 120)
    val busy = listOf(8.3 to 40, 18.6 to 60); val fan = List(17) { 7.0 + it to 150 }
    fun f(x: Double) = "%.2f".format(java.util.Locale.ROOT, x)
    for ((name, day, first) in listOf(Triple("busy  ", busy, 180), Triple("worker", worker, 480), Triple("fan   ", fan, 1800))) for ((clever, ads) in listOf(false to false, true to false, true to true)) {
        val all = List(5) { Bots.play(it + 1, 28, day, first, clever, ads) }; val r = all.sortedBy { it.lines.size * 100 - (it.lines.lastOrNull() ?: 99.0) }[2]
        println("$name ${if (clever) "clever" else "plain "} ${if (ads) "ads" else "   "} | cars (h) ${r.cars.joinToString(" ") { if (it < 0) "-" else f(it - 8) }}"); println("     stations (h) ${r.stations.joinToString(" ") { f(it - 8) }} | lines (days) ${r.lines.joinToString(" ") { f(it) }} | ${(r.seconds / r.looks).toInt()} s a look")
    }
}
