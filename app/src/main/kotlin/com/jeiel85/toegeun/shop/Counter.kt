package com.jeiel85.toegeun.shop

import android.app.Activity
import com.badlogic.gdx.Gdx
import com.jeiel85.toegeun.view.Paid
import com.jeiel85.toegeun.view.Trade
import com.jeiel85.toegeun.view.Ware

/** The ads and the shop as the game sees them. The game runs on a thread of its own: what it asks is done on the main one, and answers are handed back to the game's. */
class Counter(private val activity: Activity, private val shop: PlayShop, private val ads: PlayAds) : Trade {
    init { ads.start() }
    override val free get() = shop.free
    override val ready get() = ads.hasGift
    private fun main(what: () -> Unit) = activity.runOnUiThread(what)
    override fun watch(then: (Boolean) -> Unit) = main { ads.watch { got -> Gdx.app.postRunnable { then(got) } } }
    override fun label(w: Ware) = if (w in shop.waiting) "결제 확인 중" else shop.prices[w] ?: when (shop.state) { State.ASKING -> "확인 중"; State.NO_PLAY -> "결제 불가"; State.NO_ANSWER -> "연결 안 됨"; State.OPEN -> "준비 중" }
    override fun open(w: Ware) = w in shop.prices && w !in shop.waiting && !owns(w)
    override fun owns(w: Ware) = w.once && w in shop.owned
    override fun buy(w: Ware) = main { shop.buy(activity, w) }
    override fun restore() = main { shop.ask() }
    override fun due() = shop.due
    override fun settle(p: Paid) = main { shop.settle(p) }
}
