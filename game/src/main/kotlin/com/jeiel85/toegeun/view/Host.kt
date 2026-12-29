package com.jeiel85.toegeun.view

/** What is sold. The ids are those of the products in Play Console. `stars` are given once for each purchase; those that are not `once` can be bought again. */
enum class Ware(val id: String, val stars: Int, val once: Boolean) { NO_ADS("remove_ads", 0, true), STARTER("starter_pack", 300, true), STARS_S("stars_100", 100, false), STARS_M("stars_550", 550, false), STARS_L("stars_1500", 1500, false) }
/** A purchase that was paid for: `mark` tells it from every other one. */
class Paid(val ware: Ware, val mark: String)

/** What the game asks of whatever it runs on. */
interface Host {
    val version: String
    val trade: Trade
    /** The moment, in seconds since 1970, and by how many seconds local time is ahead of it. */
    val now: Long
    val ahead: Long
    fun read(name: String): String
    fun write(name: String, value: String)
    fun open(url: String)
    fun knock(ms: Int, strength: Float)
    /** Sends a notice at a moment (0: none), instead of the one that was asked for before. */
    fun remind(at: Long, words: String)
    /** Whether the device lets notices through at this moment. It can change while the game is away, and what the game has written down may come from another device. */
    val lets: Boolean get() = true
    /** Whether notices may be sent; asks the player if need be, and tells the answer. */
    fun askNotices(then: (Boolean) -> Unit)
    /** Leaves the game (the back key on the title). */
    fun leave()
    /** Told what happens, in a build that can be debugged (for tools/play.py). */
    fun tell(words: String) {}
    /** Whether anybody reads what `tell` is given. */
    val heard: Boolean get() = false
}

/** The ads and the shop. */
interface Trade {
    /** Whether the ads are bought off: what an ad would give is given at once. */
    val free: Boolean
    /** Whether an ad that gives something can be shown now. */
    val ready: Boolean
    /** Shows one; `then` is told whether it was watched to its reward. */
    fun watch(then: (Boolean) -> Unit)
    /** What a button that sells this says, and whether it can be pressed. */
    fun label(w: Ware): String
    fun open(w: Ware): Boolean
    fun owns(w: Ware): Boolean
    fun buy(w: Ware)
    fun restore()
    /**
     * Purchases that were paid for and not handed over yet. The game gives what was bought, writes that down together with the mark, and then calls `settle`:
     * so a purchase is neither lost nor given twice if the game ends in between.
     */
    fun due(): List<Paid>
    fun settle(p: Paid)
}

/** Where there is no shop and there are no ads (pictures, tests, the window on a computer). */
open class Bare(override val version: String = "", private val quiet: Boolean = true) : Host {
    private val kept = HashMap<String, String>()
    /** The clock, when it is set by hand. */
    var clock = 0L
    override val trade: Trade = object : Trade {
        override val free = false
        override val ready = true
        override fun watch(then: (Boolean) -> Unit) = then(true)
        override fun label(w: Ware) = when (w) { Ware.NO_ADS -> "₩4,900"; Ware.STARTER -> "₩2,900"; Ware.STARS_S -> "₩1,500"; Ware.STARS_M -> "₩5,900"; Ware.STARS_L -> "₩14,000" }
        override fun open(w: Ware) = true
        override fun owns(w: Ware) = false
        override fun buy(w: Ware) {}
        override fun restore() {}
        override fun due() = emptyList<Paid>()
        override fun settle(p: Paid) {}
    }
    override val now get() = if (clock > 0) clock else System.currentTimeMillis() / 1000
    override val ahead = 9 * 3600L
    override fun read(name: String) = kept[name].orEmpty()
    override fun write(name: String, value: String) { kept[name] = value }
    override fun open(url: String) { if (!quiet) println(url) }
    override fun knock(ms: Int, strength: Float) {}
    override fun remind(at: Long, words: String) {}
    override fun askNotices(then: (Boolean) -> Unit) = then(true)
    override fun leave() {}
}
