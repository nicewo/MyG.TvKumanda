package com.myg.tvkumanda

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.*
import android.content.*
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.os.*
import android.util.Log
import android.view.*
import android.widget.*
import kotlin.math.*

@SuppressLint("MissingPermission", "SetTextI18n", "ClickableViewAccessibility")
class MainActivity : Activity(), SensorEventListener {
    private lateinit var hid: Hid
    private lateinit var tv: TvBaglanti
    private var btMod = false
    private lateinit var durum: TextView
    private lateinit var govde: FrameLayout
    private val sensor by lazy { getSystemService(SensorManager::class.java) }
    private val adaptor by lazy { getSystemService(BluetoothManager::class.java).adapter }
    private val sira = mutableListOf<BluetoothDevice>()
    private var liste: ArrayAdapter<String>? = null
    private val ui = Handler(Looper.getMainLooper())
    private var mod = 0
    private val kol = Kol()
    private var direksiyon = true
    private var havaFare = false
    private var fareDugme = 0
    private var sonGyro = 0L
    private var artX = 0f; private var artY = 0f

    private val alici = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            @Suppress("DEPRECATION")
            val d = i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
            when (i.action) {
                BluetoothDevice.ACTION_FOUND -> d?.let { ekle(it) }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val s = i.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, 0)
                    Log.i(Hid.TAG, "bond=$s")
                    if (s == BluetoothDevice.BOND_BONDED && d != null) ui.postDelayed({ hid.baglan(d) }, 1000)
                }
                BluetoothAdapter.ACTION_STATE_CHANGED ->
                    if (i.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0) == BluetoothAdapter.STATE_ON && btMod) hazirla()
            }
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hid = Hid(this) { s -> runOnUiThread { durum.text = s } }
        tv = TvBaglanti(this, hid, { s -> runOnUiThread { durum.text = s } }) { runOnUiThread { if (btKayitli()) btBaslat() } }
        durum = TextView(this).apply { text = "Başlıyor…"; setTextColor(Color.WHITE); textSize = 15f; setPadding(dp(12), dp(8), dp(12), dp(8)) }
        govde = FrameLayout(this)
        val ust = satir(
            dugme("Bağlan", TURUNCU) { yolSec() }, dugme("Kumanda") { modSec(0) },
            dugme("Fare") { modSec(1) }, dugme("Oyun") { modSec(2) })
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(ZEMIN); fitsSystemWindows = true
            addView(durum); addView(ust, LinearLayout.LayoutParams(-1, dp(52))); addView(govde, LinearLayout.LayoutParams(-1, 0, 1f))
        })
        val f = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND); addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED); addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        // Bu yayınları yalnızca sistem gönderebilir
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(alici, f, RECEIVER_EXPORTED) else registerReceiver(alici, f)
        modSec(0)
        testKomutu(intent)
        Guncelleyici.denetle(this)
    }
    private fun yolSec() {
        AlertDialog.Builder(this).setTitle("Nasıl bağlanalım?")
            .setItems(arrayOf("Wi-Fi (önerilen, gecikmesiz)", "Bluetooth (yedek, gecikmeli)", "Güncelleme denetle (1.0.${Guncelleyici.kurulu(this)})")) { _, n ->
                if (n == 2) Guncelleyici.denetle(this, true)
                else if (n == 0) { btMod = false; hid.kes(); tv.baglan() } else { tv.kapat(); if (btBaslat()) cihazSec() }
            }.show()
    }
    private fun btKayitli() = getPreferences(0).getString("mac", null) != null
    /** İzinler tamamsa Bluetooth yolunu açar. */
    private fun btBaslat(): Boolean {
        btMod = true
        val eksik = izinler().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (eksik.isNotEmpty()) { requestPermissions(eksik.toTypedArray(), 1); return false }
        hazirla(); return true
    }
    private fun izinler() = if (Build.VERSION.SDK_INT >= 31)
        listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN) else listOf(Manifest.permission.ACCESS_FINE_LOCATION)

    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) {
        if (g.isNotEmpty() && g.all { it == PackageManager.PERMISSION_GRANTED }) hazirla() else durum.text = "Bluetooth izni gerekli"
    }
    private fun hazirla() {
        if (!adaptor.isEnabled) { startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)); return }
        hid.basla()
        getPreferences(0).getString("mac", null)?.let { hid.baglan(adaptor.getRemoteDevice(it)) }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); testKomutu(i) }

    /** Yalnızca debug derlemesinde: adb ile uçtan uca deneme. */
    private fun testKomutu(i: Intent) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        i.getStringExtra("mac")?.let { sec(adaptor.getRemoteDevice(it)) }
        when (i.getStringExtra("test")) {
            "olc" -> hid.olc { Log.i("TVKOLC", "BITTI") }
            "sag" -> bas({ hid.tus(0x4F) }, { hid.tus(0) })
            "home" -> bas({ hid.medya(0x223) }, { hid.medya(0) })
            "fare" -> repeat(40) { n -> ui.postDelayed({ hid.fare(0, 8, 4) }, n * 20L) }
            "kol" -> { kol.dugme = 1; kol.x = 255; hid.kol(kol); ui.postDelayed({ kol.dugme = 0; kol.x = 128; hid.kol(kol) }, 300) }
        }
    }
    private fun bas(a: () -> Boolean, b: () -> Boolean) { Log.i(Hid.TAG, "rapor=${a()}"); ui.postDelayed({ b() }, 60) }

    private fun sec(d: BluetoothDevice) { getPreferences(0).edit().putString("mac", d.address).apply(); hid.baglan(d) }
    private fun ekle(d: BluetoothDevice) {
        val ad = d.name ?: return
        if (sira.any { it.address == d.address }) return
        val tv = d.bluetoothClass?.deviceClass in TV_SINIF || Regex("\\bTV").containsMatchIn(ad)
        val yer = if (tv) 0 else sira.size
        sira.add(yer, d); liste?.insert((if (tv) "TV ► " else "") + ad + "\n" + d.address, yer)
    }
    private fun cihazSec() {
        sira.clear(); liste = ArrayAdapter(this, android.R.layout.simple_list_item_1)
        adaptor.bondedDevices.forEach { ekle(it) }
        adaptor.startDiscovery()
        AlertDialog.Builder(this).setTitle("TV'yi seç").setAdapter(liste) { _, n -> sec(sira[n]) }
            .setOnDismissListener { adaptor.cancelDiscovery() }.show()
    }

    private fun modSec(m: Int) {
        birakHepsi(); mod = m
        requestedOrientation = if (m == 2) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        govde.removeAllViews()
        govde.addView(when (m) { 0 -> kumanda(); 1 -> fare(); else -> oyun() })
        sensorAyarla()
    }
    private fun birakHepsi() {
        havaFare = false; fareDugme = 0
        kol.dugme = 0; kol.x = 128; kol.y = 128; kol.z = 128; kol.rz = 128; kol.gaz = 0; kol.fren = 0
        if (hid.hazir) { hid.tus(0); hid.medya(0); hid.fare(0, 0, 0); hid.kol(kol) }
    }

    private fun kumanda(): View {
        fun t(ad: String, k: Int, r: Int = PANEL) = basili(ad, r) { if (it) hid.tus(k) else hid.tus(0) }
        fun m(ad: String, k: Int, r: Int = PANEL) = basili(ad, r) { if (it) hid.medya(k) else hid.medya(0) }
        return sutun(
            satir(m("Güç", 0x30, TURUNCU), m("Sessiz", 0xE2)),
            satir(bos(), t("▲", 0x52), bos()), satir(t("◀", 0x50), t("OK", 0x28, MAVI), t("▶", 0x4F)), satir(bos(), t("▼", 0x51), bos()),
            satir(m("Geri", 0x224), m("Ana ekran", 0x223)),
            satir(m("Ses −", 0xEA), m("Oynat/Dur", 0xCD), m("Ses +", 0xE9)))
    }

    private fun fare(): View {
        var sx = 0f; var sy = 0f; var t0 = 0L; var yol = 0f
        val alan = TextView(this).apply {
            text = "Dokunmatik alan\nkaydır: imleç, dokun: tık"; gravity = Gravity.CENTER; setTextColor(Color.GRAY); background = kutu(PANEL)
            setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { sx = e.x; sy = e.y; t0 = e.eventTime; yol = 0f }
                    MotionEvent.ACTION_MOVE -> { val dx = e.x - sx; val dy = e.y - sy; sx = e.x; sy = e.y; yol += abs(dx) + abs(dy); tasi(dx * .9f, dy * .9f) }
                    MotionEvent.ACTION_UP -> if (yol < 20 && e.eventTime - t0 < 250) { hid.fare(1, 0, 0); ui.postDelayed({ hid.fare(0, 0, 0) }, 40) }
                }; true
            }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(alan, LinearLayout.LayoutParams(-1, 0, 3f))
            addView(basili("HAVA FARESİ: basılı tut, telefonu oynat", MAVI) { havaFare = it; artX = 0f; artY = 0f }, LinearLayout.LayoutParams(-1, 0, 1.3f))
            addView(satir(basili("TIK", TURUNCU) { fareDugme = if (it) 1 else 0; hid.fare(fareDugme, 0, 0) },
                basili("Geri", PANEL) { hid.medya(if (it) 0x224 else 0) }), LinearLayout.LayoutParams(-1, 0, 1f))
        }
    }
    private fun tasi(dx: Float, dy: Float) {
        artX += dx; artY += dy
        val x = artX.toInt().coerceIn(-127, 127); val y = artY.toInt().coerceIn(-127, 127)
        if (x == 0 && y == 0) return
        artX -= x; artY -= y; hid.fareTasi(fareDugme, x, y)
    }

    private fun oyun(): View {
        fun d(ad: String, bit: Int, r: Int = PANEL) = basili(ad, r) { kol.dugme = if (it) kol.dugme or (1 shl bit) else kol.dugme and (1 shl bit).inv(); hid.kol(kol) }
        val dir = dugme("", MAVI) {}
        fun yaz() { dir.text = if (direksiyon) "Direksiyon AÇIK" else "Direksiyon kapalı" }
        yaz(); dir.setOnClickListener { direksiyon = !direksiyon; if (!direksiyon) { kol.x = 128; hid.kol(kol) }; yaz(); sensorAyarla() }
        val cubuk = Cubuk(this) { x, y -> if (!direksiyon) kol.x = x; kol.y = y; hid.kolTasi(kol) }
        // Android düğme sırası: A B C X Y Z L1 R1 L2 R2 SELECT START
        val sol = sutun(satir(d("L1", 6), d("Select", 10)), basili("FREN", PANEL) { kol.fren = if (it) 255 else 0; hid.kol(kol) })
        val sag = sutun(satir(d("Start", 11), d("R1", 7)), satir(d("X", 3), d("Y", 4)), satir(d("A", 0, MAVI), d("B", 1, TURUNCU)),
            basili("GAZ", MAVI) { kol.gaz = if (it) 255 else 0; hid.kol(kol) })
        return satir(sol, sutun(dir, cubuk), sag)
    }

    // --- sensör ---
    private fun sensorAyarla() {
        sensor.unregisterListener(this)
        val tip = when { mod == 1 -> Sensor.TYPE_GYROSCOPE; mod == 2 && direksiyon -> Sensor.TYPE_GRAVITY; else -> return }
        sensor.getDefaultSensor(tip)?.let { sensor.registerListener(this, it, 10_000) }
    }
    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_GYROSCOPE) {
            if (!havaFare) return
            fun f(v: Float) = if (abs(v) < .02f) 0f else v
            // Hız x süre: örnekleme sıklığı değişse de hassasiyet aynı kalır
            val dt = if (sonGyro == 0L) 0f else ((e.timestamp - sonGyro) / 1e9f).coerceAtMost(.05f); sonGyro = e.timestamp
            tasi(-f(e.values[2]) * 1100f * dt, -f(e.values[0]) * 1100f * dt)
        } else {
            // Yatay tutuşta direksiyon açısı: ±45 derece tam kırış
            val aci = atan2(e.values[1], e.values[0])
            val x = (128 + aci / (PI.toFloat() / 4) * 127).roundToInt().coerceIn(0, 255)
            if (abs(x - kol.x) >= 2) { kol.x = x; hid.kolTasi(kol) }
        }
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    override fun onResume() {
        super.onResume(); sensorAyarla()
        if (!btMod) tv.baglan()
        else if (izinler().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } && adaptor.isEnabled) hid.basla()
    }
    override fun onPause() { birakHepsi(); sensor.unregisterListener(this); super.onPause() }
    override fun onDestroy() { unregisterReceiver(alici); tv.kapat(); hid.kapat(); super.onDestroy() }

    // --- görünüm yardımcıları ---
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun kutu(r: Int) = GradientDrawable().apply { setColor(r); cornerRadius = dp(12).toFloat() }
    private fun bos() = View(this)
    private fun dugme(ad: String, r: Int = PANEL, f: () -> Unit) = TextView(this).apply {
        text = ad; gravity = Gravity.CENTER; setTextColor(Color.WHITE); textSize = 15f; background = kutu(r); setOnClickListener { f() }
    }
    private fun basili(ad: String, r: Int, f: (Boolean) -> Unit) = TextView(this).apply {
        text = ad; gravity = Gravity.CENTER; setTextColor(Color.WHITE); textSize = 18f; background = kutu(r)
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { v.alpha = .6f; v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); f(true) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.alpha = 1f; f(false) }
            }; true
        }
    }
    private fun satir(vararg v: View) = grup(LinearLayout.HORIZONTAL, v)
    private fun sutun(vararg v: View) = grup(LinearLayout.VERTICAL, v)
    private fun grup(yon: Int, v: Array<out View>) = LinearLayout(this).apply {
        orientation = yon
        v.forEach {
            val p = if (yon == LinearLayout.HORIZONTAL) LinearLayout.LayoutParams(0, -1, 1f) else LinearLayout.LayoutParams(-1, 0, 1f)
            if (it !is LinearLayout) p.setMargins(dp(4), dp(4), dp(4), dp(4)); addView(it, p)
        }
    }
    companion object {
        val TV_SINIF = setOf(BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR, BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER, BluetoothClass.Device.AUDIO_VIDEO_SET_TOP_BOX)
        val ZEMIN = Color.parseColor("#14171C"); val PANEL = Color.parseColor("#2A303A")
        val MAVI = Color.parseColor("#1673D6"); val TURUNCU = Color.parseColor("#D9621A")
    }
}

/** Ekrandaki analog çubuk, 0..255 (orta 128). */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class Cubuk(c: Context, private val f: (Int, Int) -> Unit) : View(c) {
    private var px = 0f; private var py = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r get() = min(width, height) * .36f
    override fun onDraw(k: Canvas) {
        p.color = MainActivity.PANEL; k.drawCircle(width / 2f, height / 2f, r, p)
        p.color = MainActivity.MAVI; k.drawCircle(width / 2f + px * r, height / 2f + py * r, r * .4f, p)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) { px = 0f; py = 0f }
        else {
            px = (e.x - width / 2f) / r; py = (e.y - height / 2f) / r
            val u = hypot(px, py); if (u > 1) { px /= u; py /= u }
        }
        f((128 + px * 127).roundToInt(), (128 + py * 127).roundToInt()); invalidate(); return true
    }
}
