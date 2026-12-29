package com.jeiel85.toegeun

import com.jeiel85.toegeun.core.Car
import com.jeiel85.toegeun.core.Craft
import com.jeiel85.toegeun.core.Express
import com.jeiel85.toegeun.core.Folk
import com.jeiel85.toegeun.core.Goal
import com.jeiel85.toegeun.core.Lost
import com.jeiel85.toegeun.core.Order
import com.jeiel85.toegeun.core.Railway
import com.jeiel85.toegeun.core.Rules
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_797_900_000L
private val NOON = { _: Long -> 12 }

class RailwayTest {
    /** A railway with so much money, as a save would bring it back. */
    private fun rich(money: Double, change: (MutableMap<String, String>) -> Unit = {}): Railway {
        val m = Railway(1).write().lines().filter { '=' in it }.associateTo(LinkedHashMap()) { it.substringBefore('=') to it.substringAfter('=') }; m["money"] = "$money"; change(m)
        return Railway.read(m.entries.joinToString("\n") { "${it.key}=${it.value}" })!!
    }

    @Test fun `ten levels at once cost what ten single ones do`() { val a = rich(1e9); val b = rich(1e9); val p = a.price(Car.COMMUTE, 10); assertTrue(a.buy(Car.COMMUTE, 10)); repeat(10) { assertTrue(b.buy(Car.COMMUTE)) }; assertEquals(1e9 - p, a.money, 1e-3); assertEquals(a.money, b.money, 1e-3); assertEquals(11, a.level[0]) }
    @Test fun `able never promises more than there is money for`() { for (k in 1..60) { val r = rich(10.0 * Math.pow(1.7, k.toDouble())); val n = r.able(Car.COMMUTE); if (n > 0) assertTrue(r.price(Car.COMMUTE, n) <= r.money); assertTrue(r.price(Car.COMMUTE, n + 1) > r.money) } }
    @Test fun `carriages come in their order and only when paid for`() { val r = rich(200.0); assertFalse(r.buy(Car.LIBRARY)); assertTrue(r.buy(Car.SNACK)); assertEquals(listOf(Car.COMMUTE, Car.SNACK), r.train); assertFalse(r.buy(Car.LIBRARY)) }
    @Test fun `the best order is never worse than the given one`() { val all = Car.entries.toList(); val worth = { c: Car -> c.fare }; val sum = { t: List<Car> -> val m = Order.of(t); t.indices.sumOf { m[it] * worth(t[it]) } }; for (n in 1..12) { val b = Order.best(all.take(n), worth); assertEquals(all.take(n).toSet(), b.toSet()); assertTrue(sum(b) >= sum(all.take(n)) - 1e-9) } }
    @Test fun `what comes in while away stops after eight hours`() { val a = rich(0.0) { it["last"] = "$NOW" }; val b = rich(0.0) { it["last"] = "$NOW" }; val x = a.back(NOW + 8 * 3600, NOON)!!; val y = b.back(NOW + 80 * 3600, NOON)!!; assertEquals(x.money, y.money, 1e-6); assertEquals(8 * 3600L, y.paid); assertEquals(80 * 3600L, y.seconds) }
    @Test fun `a clock that was set back earns nothing`() { val r = rich(0.0) { it["last"] = "$NOW" }; assertNull(r.back(NOW - 5000, NOON)); assertNull(r.back(NOW - 100, NOON)); assertEquals(0.0, r.money, 0.0) }
    @Test fun `double fares count only as long as they last`() { val a = rich(0.0) { it["last"] = "$NOW"; it["boost"] = "${NOW + 3600}" }; val b = rich(0.0) { it["last"] = "$NOW" }; val x = a.back(NOW + 7200, NOON)!!.money; val y = b.back(NOW + 7200, NOON)!!.money; assertEquals(1.5, x / y, .02) }
    @Test fun `ads can save up twelve hours at most`() { val r = Railway(1); repeat(20) { r.twice(NOW) }; assertEquals(NOW + Rules.BOOST_MOST, r.boost) }
    @Test fun `a purchase is handed over once`() { val r = Railway(1); assertTrue(r.hand("a", 300, 3)); assertEquals(300, r.stars); assertEquals(3, r.coat); val q = Railway.read(r.write())!!; assertFalse(q.hand("a", 300, 3)); assertEquals(300, q.stars); assertTrue(q.hand("b", 100)); assertEquals(400, q.stars) }
    @Test fun `what was paid for stays when the railway begins anew`() { val r = Railway(1); r.hand("a", 300, 3); val q = r.anew(); assertEquals(300, q.stars); assertTrue(q.coats[3]); assertFalse(q.hand("a", 300, 3)); assertEquals(listOf(Car.COMMUTE), q.train) }
    @Test fun `a line ends after ten stations and gives stamps`() {
        val r = rich(1e30) { it["last"] = "$NOW" }; repeat(80) { r.tune() }; while (!r.terminus) r.step(1f, 12, NOW)
        assertEquals(0, r.depart()); while (r.doors > 0) assertTrue(r.board(r.choice.first())); val s = Rules.stamps(0); assertEquals(s, r.depart()); assertEquals(s, r.stamps); assertEquals(1, r.line); assertEquals(0, r.station); assertEquals(0.0, r.money, 0.0); assertEquals(0, r.aboard.sum()); assertEquals(listOf(Car.COMMUTE), r.train)
    }
    @Test fun `every station lets somebody on`() { val r = rich(1e30) { it["last"] = "$NOW" }; repeat(40) { r.tune() }; r.back(NOW + 3600, NOON); assertTrue(r.doors > 1); val n = r.doors; repeat(n) { assertEquals(3, r.choice.size); assertFalse(r.board(Folk.entries.first { it !in r.choice })); r.board(r.choice[1]) }; assertEquals(n, r.aboard.sum()); assertEquals(0, r.doors); assertTrue(r.choice.isEmpty()) }
    @Test fun `an express is opened only when it is back`() { val r = Railway(3); assertTrue(r.send(Express.HALF, NOW)); assertFalse(r.send(Express.LUNCH, NOW)); assertTrue(r.unpack(NOW + 100).isEmpty()); assertEquals(3, r.unpack(NOW + 4 * 3600).size); assertNull(r.express); assertEquals(3, r.found.sum()) }
    @Test fun `the express begins its way at nothing, also when it is quicker`() {
        for (quick in listOf(false, true)) {
            val r = rich(0.0) { m -> if (quick) m["aboard"] = Folk.entries.joinToString(",") { if (it == Folk.RACCOON) "1" else "0" } }; r.send(Express.LUNCH, NOW); val long = if (quick) 1440L else 1800L
            assertEquals(NOW + long, r.expressBack); assertEquals(0f, r.expressPart(NOW), 1e-6f); assertEquals(.5f, Railway.read(r.write())!!.expressPart(NOW + long / 2), 1e-4f); assertEquals(1f, r.expressPart(NOW + long + 60), 0f)
        }
        val old = Railway(1).also { it.send(Express.LUNCH, NOW) }.write().lines().filter { !it.startsWith("went=") }.joinToString("\n"); assertEquals(.5f, Railway.read(old)!!.expressPart(NOW + 900), 1e-4f)
    }
    @Test fun `the last things are found before long`() { val r = Railway(5); var n = 0; while (r.items < Lost.ALL && n < 1000) { r.send(Express.SHIFT, NOW); r.unpack(NOW + 9 * 3600); n++ }; assertTrue("$n", n < 40) }
    @Test fun `goals pay once`() { val r = Railway(1); repeat(20) { r.tap(0, 12) }; assertTrue(r.reward(Goal.TAP_20)); assertEquals(5, r.stars); assertFalse(r.reward(Goal.TAP_20)); assertEquals(3, r.goals.size) }
    @Test fun `days are counted and greeted`() { val r = Railway(1); r.dawn(100); assertEquals(1, r.visit); assertEquals(5, r.greet()); assertEquals(0, r.greet()); r.dawn(101); assertEquals(2, r.visit); assertEquals(10, r.greet()); r.dawn(99); assertEquals(2, r.visit); r.dawn(105); assertEquals(3, r.visit) }
    @Test fun `the whistle has to rest`() { val r = Railway(1); assertTrue(r.horn()); assertFalse(r.horn()); r.step(Rules.HORN_REST + 1, 12, NOW); assertTrue(r.horn()) }
    @Test fun `a railway is read as it was written`() { val r = rich(1e12) { it["last"] = "$NOW" }; r.buy(Car.COMMUTE, 30); r.buy(Car.SNACK); r.buy(Car.LIBRARY); r.move(0, 2); repeat(30) { r.tune() }; r.back(NOW + 4000, NOON); r.send(Express.SHIFT, NOW); r.hand("m", 100); r.buy(Craft.ENGINE); val s = r.write(); assertEquals(s, Railway.read(s)!!.write()) }
    @Test fun `other passengers can be asked for once at a station, and it costs nothing`() {
        val r = rich(1e30) { it["last"] = "$NOW" }; assertFalse(r.other()); repeat(40) { r.tune() }; r.back(NOW + 3600, NOON); assertTrue(r.doors > 1); r.give(500); val had = r.stars
        val was = r.choice; assertTrue(r.other()); assertTrue(r.choice.none { it in was }); val now = r.choice; assertFalse(r.other()); assertEquals(now, r.choice); assertEquals(had, r.stars)
        val again = Railway.read(r.write())!!; assertFalse(again.other()); assertEquals(now, again.choice)
        r.board(r.choice.first()); assertTrue(r.other()); assertEquals(had, r.stars)
    }
    @Test fun `nonsense is not a railway`() { val s = Railway(1).write(); for (bad in listOf("", "v=1", s.replace("money=0.0", "money=NaN"), s.replace("money=0.0", "money=-5"), s.replace("train=COMMUTE", "train=SNACK"), s.replace("train=COMMUTE", "train=COMMUTE,COMMUTE"), s.replace("v=1", "v=9"), s.replace("station=0", "station=99"))) assertNull(bad.take(40), Railway.read(bad)); assertNotNull(Railway.read(s)) }
    @Test fun `the planner's order pays best also with bear and hippo aboard`() { val r = rich(1e40) { it["craft"] = "0,0,0,1,0,0,0,0"; it["aboard"] = "2,0,0,0,0,0,0,0,0,0,0,0,2,0,0,0" }; for (c in Car.entries) { r.buy(c); r.buy(c, 20) }; val was = r.rate(12); r.arrange(12); assertTrue(r.rate(12) >= was); assertFalse(r.arrange(12)); assertArrayEquals(r.train.sorted().toTypedArray(), Car.entries.toTypedArray()) }
}
