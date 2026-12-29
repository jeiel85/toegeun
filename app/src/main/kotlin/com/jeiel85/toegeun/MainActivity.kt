package com.jeiel85.toegeun

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.jeiel85.toegeun.shop.Counter
import com.jeiel85.toegeun.shop.PlayAds
import com.jeiel85.toegeun.shop.PlayShop
import com.jeiel85.toegeun.view.Game
import com.jeiel85.toegeun.view.Host
import com.jeiel85.toegeun.view.Trade
import java.util.TimeZone

private const val ASK_NOTICES = 7

class MainActivity : AndroidApplication(), Host {
    private val kept by lazy { getSharedPreferences("railway", Context.MODE_PRIVATE) }
    private val vibrator by lazy { if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator else @Suppress("DEPRECATION") (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator) }
    private lateinit var shop: PlayShop
    private var asked = false
    private var answer: ((Boolean) -> Unit)? = null
    override lateinit var trade: Trade; private set
    override val version by lazy { packageManager.getPackageInfo(packageName, 0).versionName.orEmpty() }
    /** Whether what happens is written to the log (tag "toegeun"), for tools/play.py: the game is one picture, and the script has to know what is on it. */
    private val talks by lazy { applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tell: ((String) -> Unit)? = if (talks) ::tell else null
        shop = PlayShop(this, getSharedPreferences("play", Context.MODE_PRIVATE), tell); trade = Counter(this, shop, PlayAds(this, { shop.free }, tell))
        calm(); initialize(Game(this), AndroidApplicationConfiguration().apply { useImmersiveMode = true; renderUnderCutout = true; useAccelerometer = false; useCompass = false; numSamples = 0; maxSimultaneousSounds = 20 })
    }
    /** Sixty pictures a second are plenty for a train that is left running, and 120 or 144 would only warm the device. */
    private fun calm() {
        @Suppress("DEPRECATION") val d = windowManager.defaultDisplay; val m = d.mode
        val to = d.supportedModes.filter { it.physicalWidth == m.physicalWidth && it.physicalHeight == m.physicalHeight && it.refreshRate in 50f..61f }.maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = to.modeId }
    }
    // (Coming back, Play is asked again what is owned: a purchase may have been made, or given back, meanwhile. And whoever is here needs no notice.)
    override fun onResume() { super.onResume(); getSystemService(NotificationManager::class.java).cancelAll(); Reminder.set(this, 0, ""); if (asked) shop.ask(); asked = true }
    override fun onDestroy() { shop.close(); super.onDestroy() }

    override val now get() = System.currentTimeMillis() / 1000
    override val ahead get() = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 1000L
    override fun read(name: String) = kept.getString(name, "").orEmpty()
    override fun write(name: String, value: String) { kept.edit().putString(name, value).apply() }
    override fun open(url: String) { runOnUiThread { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: ActivityNotFoundException) { Log.w("toegeun", "nothing here opens $url", e) } } }
    override fun knock(ms: Int, strength: Float) { if (vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createOneShot(ms.toLong(), (strength * 255).toInt().coerceIn(1, 255))) }
    override fun remind(at: Long, words: String) = Reminder.set(this, at, words)
    override val lets get() = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    override fun askNotices(then: (Boolean) -> Unit) {
        runOnUiThread {
            val back = { yes: Boolean -> Gdx.app.postRunnable { then(yes) } }; val open = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
            if (open || Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) back(open) else { answer = back; requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), ASK_NOTICES) }
        }
    }
    override fun onRequestPermissionsResult(code: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code == ASK_NOTICES) { answer?.invoke(results.firstOrNull() == PackageManager.PERMISSION_GRANTED); answer = null }
    }
    override fun leave() { runOnUiThread { moveTaskToBack(true) } }
    override val heard get() = talks
    override fun tell(words: String) { if (talks) Log.d("toegeun", words) }
}
