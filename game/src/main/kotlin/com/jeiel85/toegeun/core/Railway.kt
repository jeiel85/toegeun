package com.jeiel85.toegeun.core

import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/** The numbers of the game in one place. */
object Rules {
    const val GROW = 1.136              // each level costs so much more than the one before
    const val BOILER = 1.3              // each new boiler multiplies all fares by this
    const val STATIONS = 10             // on a line
    const val HORN = 20f                // seconds the whistle lasts, …
    const val HORN_TIMES = 3.0          // … how much is earned meanwhile, …
    const val HORN_REST = 150f          // … and seconds until it can be blown again
    const val AWAY = 8                  // hours that are earned while nobody looks
    const val BOOST = 2 * 3_600L        // seconds of double fares an ad gives, …
    const val BOOST_MOST = 12 * 3_600L  // … and how many can be saved up
    const val ADS_A_DAY = 10
    const val JUMP = 4 * 3_600L         // seconds that a jump in time covers
    const val JUMP_STARS = 40
    const val TWICE_STARS = 3           // for a thing that was found before
    val MARKS = intArrayOf(10, 25, 50, 100, 150, 200, 250, 300, 350, 400, 450, 500, 600, 700, 800, 900, 1000)
    /** How often a carriage of this level has doubled. */
    fun doubled(level: Int) = MARKS.count { level >= it }
    fun nextMark(level: Int) = MARKS.firstOrNull { it > level } ?: (level + 100)
    /** How far it is to a station, in seconds of an engine that was never tuned. */
    fun leg(line: Int, station: Int) = 45.0 * 4.68.pow(station) * 3.0.pow(line)
    fun tuning(level: Int) = 1.25.pow(level)
    fun tuningPrice(level: Int) = 60.0 * 2.345.pow(level)
    fun stamps(line: Int) = 8 + 4 * line
}

/** The whole state of somebody's railway, and all that can be done to it. It knows nothing of screens; the time is given to it (`now`, in seconds since 1970). */
class Railway(seed: Int = Random.nextInt()) {
    private var dice = Random(seed)
    var money = 0.0; private set
    var stars = 0; private set
    var stamps = 0; private set
    val level = IntArray(Car.entries.size)
    /** The carriages in their order, front first. */
    var train = listOf(Car.COMMUTE); private set
    var engine = 0; private set
    var line = 0; private set
    /** Stations reached on this line, and how much of the way to the next one is done (in seconds of an untuned engine). */
    var station = 0; private set
    var way = 0.0; private set
    val aboard = IntArray(Folk.entries.size)
    /** Stations where nobody was chosen yet. */
    var doors = 0; private set
    var choice: List<Folk> = emptyList(); private set
    val craft = IntArray(Craft.entries.size)
    val found = IntArray(Lost.ALL)
    private val tallies = IntArray(Tally.entries.size)
    val done = BooleanArray(Goal.entries.size)
    var most = 1; private set          // carriages in the longest train there was
    var top = 1; private set           // the highest level there was
    var hornLeft = 0f; private set
    var hornRest = 0f; private set
    var boost = 0L; private set        // the moment double fares end
    var express: Express? = null; private set
    var expressBack = 0L; private set
    var expressWent = 0L; private set
    var day = 0L; private set; var ads = 0; private set; var visit = 0; private set; var greeted = false; private set
    var last = 0L; private set
    var earned = 0.0; private set      // on this line
    /** The colour of the train, and which colours are owned (the first always is). */
    var coat = 0; private set
    val coats = BooleanArray(4) { it == 0 }
    /** Marks of purchases that were handed over already. */
    private val given = LinkedHashSet<String>()
    /** Whether the co-driver buys by itself. */
    var pilots = true

    init { level[0] = 1 }

    // ---- what is counted
    fun tally(t: Tally): Int = tallies[t.ordinal]
    fun count(t: Tally, n: Int = 1) { tallies[t.ordinal] = min(1_000_000_000L, tallies[t.ordinal].toLong() + n).toInt() }
    val items: Int get() = found.count { it > 0 }
    fun shelf(k: Int): Boolean = (0 until Lost.EACH).all { found[k * Lost.EACH + it] > 0 }
    val shelves: Int get() = (0 until Lost.SHELVES).count(::shelf)
    fun has(c: Craft): Int = craft[c.ordinal]
    fun of(f: Folk): Int = aboard[f.ordinal]
    /** The three goals in hand. */
    val goals: List<Goal> get() = Goal.entries.filter { !done[it.ordinal] }.take(3)
    fun reached(g: Goal) = !done[g.ordinal] && g.have(this) >= g.need
    fun reward(g: Goal): Boolean { if (g !in goals || !reached(g)) return false; done[g.ordinal] = true; stars += g.stars; return true }
    val land get() = Land.entries[(line + min(station, Rules.STATIONS - 1) / 2) % Land.entries.size]
    val terminus: Boolean get() = station >= Rules.STATIONS

    // ---- what is earned
    private val all: Double get() = Rules.BOILER.pow(has(Craft.ENGINE)) * 12.8.pow(line) * (1 + .2 * of(Folk.MOLE)) * (if (shelf(0)) 1.25 else 1.0)
    /** What a carriage earns before its place counts. */
    fun plain(c: Car) = level[c.ordinal].let { l -> if (l == 0) 0.0 else c.fare * l * 2.0.pow(Rules.doubled(l)) } * all * kin(c)
    private fun kin(c: Car): Double {
        var m = 1.0
        if (c == Car.COMMUTE || c == Car.MAIL) m += of(Folk.PENGUIN)
        if (c == Car.SLEEP || c == Car.BATH) m += of(Folk.SLOTH)
        if (c == Car.GARDEN || c == Car.STAR || c == Car.LIBRARY) m += of(Folk.DEER)
        return m * if (c.noisy) 1 + .6 * of(Folk.PARROT) else 1 + .25 * of(Folk.OTTER)
    }
    /** What each carriage of the train earns a second at an hour of the day, without the whistle and without double fares. */
    fun fares(hour: Int, order: List<Car> = train): DoubleArray {
        val m = Order.of(order); val sky = if (hour in 7..18) 1 + .35 * of(Folk.ROOSTER) else 1 + .5 * of(Folk.OWL)
        return DoubleArray(order.size) { i -> plain(order[i]) * m[i] * sky * (if (i == 0) 1.0 + of(Folk.BEAR) else 1.0) * (if (i == order.size - 1) 1.0 + of(Folk.HIPPO) else 1.0) }
    }
    fun rate(hour: Int, order: List<Car> = train) = fares(hour, order).sum()
    val times get() = if (hornLeft > 0) Rules.HORN_TIMES + .5 * has(Craft.HORN) else 1.0
    fun doubling(now: Long) = if (now < boost) 2.0 else 1.0
    fun income(hour: Int, now: Long) = rate(hour) * times * doubling(now)
    val speed: Double get() = Rules.tuning(engine) * (1 + .15 * has(Craft.RAILS)) * (1 + .2 * of(Folk.RABBIT)) * (if (shelf(3)) 1.2 else 1.0)
    val leg: Double get() = Rules.leg(line, min(station, Rules.STATIONS - 1))
    /** Seconds until the next station. */
    val eta get() = if (terminus) 0.0 else (leg - way) / speed
    val hornLasts get() = Rules.HORN + 5 * of(Folk.DOG) + (if (shelf(2)) 5 else 0)
    /** Seconds that are earned while nobody looks. */
    val patience get() = (Rules.AWAY + 2 * has(Craft.NIGHTSHIFT) + if (shelf(1)) 2 else 0) * 3_600L

    // ---- what is paid
    private val thrift get() = .92.pow(of(Folk.FOX)) * if (shelf(4)) .9 else 1.0
    /** What `n` more levels of a carriage cost. */
    fun price(c: Car, n: Int = 1): Double { val l = level[c.ordinal]; val first = c.price * Rules.GROW.pow(max(0, l - 1)) * thrift; return if (l == 0) c.price * thrift + (if (n > 1) c.price * thrift * (Rules.GROW.pow(n - 1) - 1) / (Rules.GROW - 1) else 0.0) else first * Rules.GROW * (Rules.GROW.pow(n) - 1) / (Rules.GROW - 1) }
    /** How many levels there is money for. */
    fun able(c: Car): Int { if (money < price(c)) return 0; val p = price(c); var n = floor(ln(money * (Rules.GROW - 1) / p + 1) / ln(Rules.GROW)).toInt().coerceIn(1, 1000); while (n > 1 && price(c, n) > money) n--; return n }
    val coming get() = Car.entries.firstOrNull { level[it.ordinal] == 0 }
    /** The next carriage is couped on at the end; levels go to one that is there. */
    fun buy(c: Car, n: Int = 1): Boolean {
        val cost = price(c, n); if (n < 1 || cost > money || (level[c.ordinal] == 0 && c != coming)) return false
        money -= cost; if (level[c.ordinal] == 0) train = train + c
        level[c.ordinal] += n; count(Tally.LEVELS, n); most = max(most, train.size); top = max(top, level[c.ordinal]); return true
    }
    val tuningPrice get() = Rules.tuningPrice(engine) * 8.35.pow(line) * thrift
    fun tune(): Boolean { if (tuningPrice > money || terminus) return false; money -= tuningPrice; engine++; return true }
    fun move(from: Int, to: Int): Boolean { if (from == to || from !in train.indices || to !in train.indices) return false; train = train.toMutableList().also { it.add(to, it.removeAt(from)) }; count(Tally.MOVES); return true }
    /** Puts the train in its best order, for one who has the plan of it. */
    fun arrange(hour: Int): Boolean { if (has(Craft.PLANNER) == 0) return false; val b = suggest(hour); if (b == train) return false; train = b; count(Tally.MOVES); return true }
    /** (Bear and hippo look at the ends: the few orders with another carriage there are tried as well.) */
    fun suggest(hour: Int): List<Car> { var b = Order.best(train, ::plain); if (rate(hour, b) < rate(hour)) b = train; for (i in b.indices) for (e in listOf(0, b.size - 1)) { val t = b.toMutableList().also { it.add(e, it.removeAt(i)) }; if (rate(hour, t) > rate(hour, b) * 1.0000001) b = t }; return b }
    fun buy(c: Craft): Boolean { val l = has(c); if (l >= c.most || stamps < c.price(l)) return false; stamps -= c.price(l); craft[c.ordinal]++; return true }

    // ---- what happens
    /** A tap on a carriage: a second of its fares, at least a little. */
    fun tap(at: Int, hour: Int): Double { val f = max(1.0, fares(hour).getOrElse(at) { 0.0 }) * (1 + 2 * of(Folk.CAT)) * (if (hornLeft > 0) 2 else 1); gain(f); count(Tally.TAPS); return f }
    fun horn(): Boolean { if (hornRest > 0f) return false; hornLeft = hornLasts; hornRest = Rules.HORN_REST; count(Tally.HORNS); return true }
    /** A falling star that was caught: some minutes of fares, now and then a star to keep. */
    fun wish(hour: Int, now: Long): Pair<Double, Int> { val f = max(20.0, rate(hour) * doubling(now) * (90 + dice.nextInt(120))); val s = if (dice.nextInt(4) == 0) 1 + dice.nextInt(2) else 0; gain(f); stars += s; count(Tally.STARS); return f to s }
    private fun gain(x: Double) { money += x; earned += x }

    /** Time goes by while somebody looks on. Gives true when a station is reached. */
    fun step(dt: Float, hour: Int, now: Long): Boolean {
        gain(income(hour, now) * dt); hornLeft = max(0f, hornLeft - dt); hornRest = max(0f, hornRest - dt); last = max(last, now)
        return run(speed * dt * if (hornLeft > 0) 2.0 else 1.0) > 0
    }
    /** Goes so far; gives the number of stations reached. */
    private fun run(far: Double): Int { var left = far; var n = 0; while (!terminus && left > 0) { val need = leg - way; if (left < need) { way += left; left = 0.0 } else { left -= need; way = 0.0; station++; doors++; stars += if (shelf(5)) 3 else 2; count(Tally.STATIONS); n++ } }; if (n > 0) offer(); return n }

    class Back(val seconds: Long, val paid: Long, val money: Double, val stations: Int)
    /** What came in since the railway was last looked at. `hour` tells the hour of a moment. (A clock that was set back earns nothing.) */
    fun back(now: Long, hour: (Long) -> Int): Back? {
        val from = last; last = max(last, now); if (from == 0L || now <= from) return null
        val gone = now - from; hornLeft = 0f; hornRest = max(0f, hornRest - gone)
        return pass(from, gone, min(gone, patience), hour, 1 + .3 * of(Folk.TURTLE))
    }
    private fun pass(from: Long, gone: Long, paid: Long, hour: (Long) -> Int, times: Double): Back {
        var t = 0L; var sum = 0.0; val piece = max(600L, paid / 200)
        while (t < paid) { val d = min(piece, paid - t); val two = (min(boost, from + t + d) - (from + t)).coerceIn(0, d); sum += rate(hour(from + t)) * times * (d + two); t += d }
        gain(sum); return Back(gone, paid, sum, run(speed * paid))
    }
    /** Jumps ahead in time, for stars. The clock itself stays. */
    fun jump(now: Long, hour: (Long) -> Int): Back? { if (stars < Rules.JUMP_STARS) return null; stars -= Rules.JUMP_STARS; return pass(now, Rules.JUMP, Rules.JUMP, hour, 1.0) }
    /** An ad was watched for more of what came in. */
    fun again(b: Back) = gain(b.money)
    fun give(s: Int) { stars += s }
    fun spend(s: Int): Boolean { if (stars < s) return false; stars -= s; return true }

    /** Hands a purchase over: its stars, and a colour if it has one. False if that was done before. */
    fun hand(mark: String, stars: Int, coat: Int = -1): Boolean { if (!given.add(mark)) return false; this.stars += stars; if (coat in coats.indices) { coats[coat] = true; this.coat = coat }; while (given.size > 200) given.remove(given.first()); return true }
    /** Paints the train: buys the colour first if it is not owned. */
    fun paint(k: Int, price: Int): Boolean { if (k !in coats.indices || k == coat) return false; if (!coats[k]) { if (price < 0 || !spend(price)) return false; coats[k] = true }; coat = k; return true }

    // ---- stations
    private fun offer() { if (doors > 0 && choice.isEmpty()) deal() }
    private fun deal() { val n = 3 + has(Craft.CLERK); val b = choice; choice = Folk.entries.filter { it !in b }.shuffled(dice).take(n) }
    /** Whether other passengers were asked for at this station already. It is free and works once: chance is never for sale, not even for stars, as those can be bought. */
    var asked = false; private set
    fun other(): Boolean { if (doors == 0 || asked) return false; asked = true; deal(); return true }
    fun board(f: Folk): Boolean { if (doors == 0 || f !in choice) return false; aboard[f.ordinal]++; doors--; asked = false; choice = emptyList(); offer(); return true }
    /** From the end of a line the train sets out on the next one: money, carriages and passengers stay behind, stamps are given for it. */
    fun depart(): Int {
        if (!terminus || doors > 0) return 0
        val s = Rules.stamps(line); stamps += s; count(Tally.LINES); line++; station = 0; way = 0.0; engine = 0; money = 0.0; earned = 0.0; aboard.fill(0); level.fill(0); hornLeft = 0f; hornRest = 0f
        val n = 1 + has(Craft.HEADSTART); train = Car.entries.take(n); for (c in train) level[c.ordinal] = if (n == 1) 1 else 10
        return s
    }

    // ---- the express
    fun send(e: Express, now: Long): Boolean { if (express != null) return false; express = e; expressWent = now; expressBack = now + lasts(e); return true }
    /** For how many seconds an express that is sent now stays away. */
    fun lasts(e: Express) = (e.seconds * if (of(Folk.RACCOON) > 0) .8 else 1.0).toLong()
    /** How much of its way the express has behind it, 0 to 1. */
    fun expressPart(now: Long) = ((now - expressWent).toFloat() / (expressBack - expressWent).coerceAtLeast(1)).coerceIn(0f, 1f)
    fun arrived(now: Long) = express != null && now >= expressBack
    /** Opens its boxes: what was in each. Things that were found before are changed for stars. */
    fun unpack(now: Long): List<Int> {
        if (!arrived(now)) return emptyList(); val e = express!!; express = null; count(Tally.EXPRESSES)
        // (What is still missing comes up more often, so that the last shelf does not take for ever.)
        return List(e.boxes) { var k = dice.nextInt(Lost.ALL); if (found[k] > 0) k = dice.nextInt(Lost.ALL); if (found[k] > 0) stars += Rules.TWICE_STARS; found[k]++; k }
    }

    // ---- days and ads
    /** A new day (its number since 1970, where the player is): the ads are counted anew and there is a greeting. (Days that were missed cost nothing: the next one simply goes on.) */
    fun dawn(today: Long) { if (today > day) { visit++; day = today; ads = 0; greeted = false } }
    val greeting get() = 5 + 5 * ((visit - 1).coerceAtLeast(0) % 7)
    fun greet(): Int { if (greeted) return 0; greeted = true; val g = greeting; stars += g; return g }
    val adsLeft get() = Rules.ADS_A_DAY - ads
    fun watched() { ads++ }
    fun twice(now: Long) { boost = min(max(boost, now) + Rules.BOOST, now + Rules.BOOST_MOST) }

    // ---- the co-driver
    /** Buys what pays back soonest, as long as it is on. Gives how often. */
    fun drive(hour: Int, most: Int = 1): Int { if (has(Craft.PILOT) == 0 || !pilots) return 0; var n = 0; while (n < most && Bots.buyBest(this, hour)) n++; return n }

    /** Begins the railway anew. What was paid for goes along: the stars, the colours, the marks of purchases; and so do the goals that gave stars already. */
    fun anew(): Railway { val o = this; return Railway().apply { stars = o.stars; coat = o.coat; o.coats.copyInto(coats); o.done.copyInto(done); given.addAll(o.given); day = o.day; ads = o.ads; visit = o.visit; greeted = o.greeted; last = o.last } }

    // ---- kept
    fun write(): String = buildString {
        fun put(k: String, v: Any) { append(k).append('=').append(v).append('\n') }
        put("v", 1); put("money", money); put("stars", stars); put("stamps", stamps); put("level", level.joinToString(",")); put("train", train.joinToString(",") { it.name }); put("engine", engine); put("line", line); put("station", station); put("way", way)
        put("aboard", aboard.joinToString(",")); put("doors", doors); put("asked", asked); put("choice", choice.joinToString(",") { it.name }); put("craft", craft.joinToString(",")); put("found", found.joinToString(",")); put("tally", tallies.joinToString(",")); put("done", done.joinToString(",") { if (it) "1" else "0" })
        put("most", most); put("top", top); put("rest", hornRest); put("boost", boost); put("express", express?.name.orEmpty()); put("back", expressBack); put("went", expressWent); put("day", day); put("ads", ads); put("visit", visit); put("greeted", greeted); put("last", last); put("earned", earned); put("pilots", pilots); put("coat", coat); put("coats", coats.joinToString(",") { if (it) "1" else "0" }); put("given", given.joinToString(","))
    }

    companion object {
        /** Reads what `write` wrote. Null if it makes no sense: then there is no railway in it. (Lists may be shorter than they are now: new kinds are only ever added at the end.) */
        fun read(s: String): Railway? = try {
            val m = s.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            fun num(k: String) = m.getValue(k).toDouble().also { require(it.isFinite() && it >= 0) { k } }
            fun int(k: String) = num(k).toInt()
            fun ints(k: String, to: IntArray) { m.getValue(k).split(",").take(to.size).forEachIndexed { i, v -> to[i] = v.toInt().also { require(it >= 0) { k } } } }
            require(int("v") == 1)
            Railway().apply {
                money = num("money"); stars = int("stars"); stamps = int("stamps"); ints("level", level); train = m.getValue("train").split(",").map { Car.valueOf(it) }
                require(train.isNotEmpty() && train.toSet().size == train.size && Car.entries.all { (it in train) == (level[it.ordinal] > 0) })
                engine = int("engine"); line = int("line"); station = int("station"); require(station <= Rules.STATIONS); way = num("way"); ints("aboard", aboard); doors = int("doors"); asked = m["asked"] == "true"; choice = m.getValue("choice").split(",").filter { it.isNotEmpty() }.map { Folk.valueOf(it) }
                ints("craft", craft); ints("found", found); ints("tally", tallies); m.getValue("done").split(",").take(done.size).forEachIndexed { i, v -> done[i] = v == "1" }
                most = int("most"); top = int("top"); hornRest = num("rest").toFloat(); boost = num("boost").toLong(); express = m.getValue("express").takeIf { it.isNotEmpty() }?.let { Express.valueOf(it) }; expressBack = num("back").toLong(); expressWent = m["went"]?.toLongOrNull() ?: (expressBack - (express?.seconds ?: 0))
                day = num("day").toLong(); ads = int("ads"); visit = int("visit"); greeted = m["greeted"] == "true"; last = num("last").toLong(); earned = num("earned"); pilots = m["pilots"] != "false"; m["coats"]?.split(",")?.take(4)?.forEachIndexed { i, v -> coats[i] = i == 0 || v == "1" }; coat = m["coat"]?.toIntOrNull()?.takeIf { it in 0..3 && coats[it] } ?: 0; m["given"]?.split(",")?.filterTo(given) { it.isNotEmpty() }
                dice = Random(s.hashCode()); offer()
            }
        } catch (e: IllegalArgumentException) { null } catch (e: NoSuchElementException) { null }
    }
}
