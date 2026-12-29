package com.jeiel85.toegeun.shop

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.jeiel85.toegeun.view.Paid
import com.jeiel85.toegeun.view.Ware
import java.security.MessageDigest

/** Whether Play can be asked at all: no answer yet, answered, no billing on this device, or Play could not be reached. */
enum class State { ASKING, OPEN, NO_PLAY, NO_ANSWER }

/**
 * The shop on Google Play, for everything in `Ware`. There is no server: what Play says is owned is the truth.
 *
 * A purchase that was paid for waits in `due` until the game has handed it over and written that down (`settle`). Only then is Play told: stars are consumed, so that they can be bought again,
 * and what is owned for good is acknowledged. If the game ends in between, Play still names the purchase the next time, and the game knows its mark. (Play gives the money back for one that is not
 * acknowledged within three days.) `tell`, if given, is told what happens.
 */
class PlayShop(context: Context, private val kept: SharedPreferences, private val tell: ((String) -> Unit)? = null) {
    // (Written on the main thread, read on the game's.)
    @Volatile var state = State.ASKING; private set
    @Volatile var prices: Map<Ware, String> = emptyMap(); private set
    /** What is owned for good. That the ads are bought off is also remembered on the device, so that an owner sees no ad before Play has answered. */
    @Volatile var owned: Set<Ware> = if (kept.getBoolean("noads", false)) setOf(Ware.NO_ADS) else emptySet(); private set
    /** Bought in a way that is paid later: nothing is given until the money has arrived. */
    @Volatile var waiting: Set<Ware> = emptySet(); private set
    @Volatile var due: List<Paid> = emptyList(); private set
    val free get() = Ware.NO_ADS in owned
    private val main = Handler(Looper.getMainLooper())
    private val details = HashMap<Ware, ProductDetails>()
    private val tokens = HashMap<String, Purchase>()
    private var connecting = false
    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases -> main.post { bought(result, purchases.orEmpty()) } }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    init {
        connect()
        // (Play is not waited for without end: asked and not answered in a while, it could not be reached.)
        main.postDelayed({ if (state == State.ASKING) set(State.NO_ANSWER) }, 12_000)
    }
    private fun set(to: State) { if (to != state) { state = to; tell?.invoke("shop $to") } }

    private fun connect() {
        if (connecting) return
        connecting = true
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                main.post {
                    connecting = false
                    when (result.responseCode) { BillingResponseCode.OK -> ask(); BillingResponseCode.BILLING_UNAVAILABLE, BillingResponseCode.FEATURE_NOT_SUPPORTED -> set(State.NO_PLAY); else -> set(State.NO_ANSWER) }
                }
            }
            override fun onBillingServiceDisconnected() { main.post { connecting = false } }
        })
    }

    /** Asks Play again what is owned and what is for sale (also what "구매 복원" does: a purchase made on another device is found). */
    fun ask() {
        if (!client.isReady) { connect(); return }
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()) { result, purchases -> main.post { if (result.responseCode == BillingResponseCode.OK) take(purchases, true) else set(State.NO_ANSWER) } }
        val all = Ware.entries.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it.id).setProductType(ProductType.INAPP).build() }
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(all).build()) { result, found ->
            main.post {
                if (result.responseCode != BillingResponseCode.OK) { set(State.NO_ANSWER); return@post }
                details.clear(); val now = HashMap<Ware, String>()
                for (d in found.productDetailsList) { val w = Ware.entries.firstOrNull { it.id == d.productId } ?: continue; val price = d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice ?: continue; details[w] = d; now[w] = price }
                prices = now; set(State.OPEN); tell?.invoke("shop sells ${now.size}")
            }
        }
    }

    private fun mark(p: Purchase, w: Ware) = MessageDigest.getInstance("SHA-256").digest("${p.purchaseToken} ${w.id}".toByteArray()).take(12).joinToString("") { "%02x".format(it) }
    /** Sorts what Play names: owned, waited for, or to be handed over. `whole`: these are all there are, so what is not among them is not owned (any more). */
    private fun take(purchases: List<Purchase>, whole: Boolean) {
        val have = HashSet<Ware>(); val later = HashSet<Ware>(); val give = ArrayList(due); val settled = kept.getStringSet("settled", emptySet()).orEmpty()
        for (p in purchases) for (id in p.products) {
            val w = Ware.entries.firstOrNull { it.id == id } ?: continue
            if (p.purchaseState != Purchase.PurchaseState.PURCHASED) { later += w; continue }
            if (w.once) have += w; val m = mark(p, w); tokens[m] = p; if (m !in settled && give.none { it.mark == m }) give += Paid(w, m) else if (m in settled) finish(w, p)
        }
        owned = if (whole) have else owned + have; waiting = if (whole) later else waiting + later - have; due = give; if (kept.getBoolean("noads", false) != free) kept.edit().putBoolean("noads", free).apply()
        tell?.invoke("shop owned ${owned.joinToString()} waiting ${waiting.joinToString()} due ${due.size}")
    }
    /** The game has handed it over and written that down. */
    fun settle(paid: Paid) {
        due = due.filter { it.mark != paid.mark }; val p = tokens[paid.mark] ?: return
        if (paid.ware.once) kept.edit().putStringSet("settled", kept.getStringSet("settled", emptySet()).orEmpty() + paid.mark).apply(); finish(paid.ware, p)
    }
    private fun finish(w: Ware, p: Purchase) {
        if (!w.once) client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { result, _ -> tell?.invoke("shop consumed ${result.responseCode}") }
        else if (!p.isAcknowledged) client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { result -> tell?.invoke("shop acknowledged ${result.responseCode}") }
    }

    /** Opens Play's own sheet to buy it, if it is for sale. */
    fun buy(activity: Activity, w: Ware) {
        val d = details[w] ?: return; val token = d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
        val what = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).apply { if (token != null) setOfferToken(token) }.build()
        val result = client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(what)).build()); tell?.invoke("shop buying ${w.id} ${result.responseCode}")
    }
    /** Play tells of a purchase (made here just now, or one that was waited for and has arrived). */
    private fun bought(result: BillingResult, purchases: List<Purchase>) {
        tell?.invoke("shop bought ${result.responseCode} ${purchases.size}")
        when (result.responseCode) { BillingResponseCode.OK -> take(purchases, false); BillingResponseCode.ITEM_ALREADY_OWNED -> ask(); else -> Unit }
    }
    fun close() = client.endConnection()
}
