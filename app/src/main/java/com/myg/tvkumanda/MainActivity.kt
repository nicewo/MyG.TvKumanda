package com.myg.tvkumanda

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.bluetooth.*
import android.content.*
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.hardware.*
import android.os.*
import android.text.*
import android.util.Log
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import kotlin.math.*

@SuppressLint("MissingPermission", "SetTextI18n")
class MainActivity : Activity(), SensorEventListener, Yuzey.Isler {
    private lateinit var hid: Hid
    private lateinit var tv: TvBaglanti
    private var btMod = false
    private lateinit var durum: TextView
    private lateinit var nokta: View
    private lateinit var kok: FrameLayout
    private lateinit var ust: View
    private lateinit var govde: FrameLayout
    private lateinit var altMenu: LinearLayout
    private val sekmeler = ArrayList<Sekme>()
    private val sensor by lazy { getSystemService(SensorManager::class.java) }
    private val adaptor by lazy { getSystemService(BluetoothManager::class.java).adapter }
    private val ayar by lazy { getSharedPreferences("ayar", 0) }
    private val sira = mutableListOf<BluetoothDevice>()
    private var liste: ArrayAdapter<String>? = null
    private val ui = Handler(Looper.getMainLooper())
    private var mod = 0
    private val kol = Kol()
    private val dokunma = Hareket(); private val hava = Hareket(); private val teker = Hareket()
    private var yaris = true
    private var havaFare = false
    private var fareDugme = 0
    private var sonGyro = 0L
    private var artX = 0f; private var artY = 0f
    private var direksiyon: Direksiyon? = null
    private var yazi: View? = null; private var yaziOto = false
    private var bekleyenAdres: String? = null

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
        ayarOku()
        hid = Hid(this) { s -> runOnUiThread { durumYaz(s) } }
        hid.tvKlavye = { acik -> runOnUiThread { tvKlavye(acik) } }
        tv = TvBaglanti(this, hid, { s -> runOnUiThread { durumYaz(s) } }, { y -> runOnUiThread { if (btKayitli()) btBaslat() else if (y && !yardimAcildi && !isFinishing && !isDestroyed) { yardimAcildi = true; yardim() } } }) { runOnUiThread { if (mod == 0 && yazi == null) modSec(0) } }
        govde = FrameLayout(this).apply { clipChildren = false }
        ust = ustCubuk()
        altMenu = LinearLayout(this).apply { setPadding(dp(10), dp(4), dp(10), dp(6))
            for ((i, x) in listOf(Simge.KUMANDA to "Kumanda", Simge.DOKUN to "Fare", Simge.KOL to "Oyun").withIndex()) { val t = Sekme(context, x.first, x.second) { modSec(i) }; sekmeler += t; addView(t, LinearLayout.LayoutParams(0, dp(56), 1f)) } }
        val sayfa = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false
            addView(ust, LinearLayout.LayoutParams(-1, dp(60))); addView(govde, LinearLayout.LayoutParams(-1, 0, 1f)); addView(altMenu, LinearLayout.LayoutParams(-1, -2)) }
        kok = FrameLayout(this).apply { background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF0B1530.toInt(), 0xFF070B18.toInt())); addView(sayfa, FrameLayout.LayoutParams(-1, -1))
            // Çubuklar ve telefon klavyesi içeriğin üstünü örtmesin
            setOnApplyWindowInsetsListener { v, i ->
                if (Build.VERSION.SDK_INT >= 30) i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()).let { v.setPadding(it.left, it.top, it.right, it.bottom) }
                else @Suppress("DEPRECATION") v.setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom)
                i } }
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        @Suppress("DEPRECATION") run { window.statusBarColor = 0; window.navigationBarColor = 0 }
        setContentView(kok)
        val f = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND); addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED); addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        // Bu yayınları yalnızca sistem gönderebilir
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(alici, f, RECEIVER_EXPORTED) else registerReceiver(alici, f)
        modSec(0)
        gelen(intent)
        Guncelleyici.denetle(this)
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    // --- bağlantı ---
    private fun durumYaz(s: String) {
        val bagli = hid.hazir; durum.text = s
        nokta.background = kutu(nokta.dp(5), if (bagli) 0xFF3BE08F.toInt() else if (s.endsWith("…") || "onayla" in s || "yor" in s) 0xFFFFC53D.toInt() else 0xFFFF5D5D.toInt())
        if (hid.wifi) bekleyenAdres?.let { bekleyenAdres = null; if (hid.adres(it)) mesaj("TV'de açılıyor") }
    }
    private fun mesaj(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun baglantiSec() = alttan("Bağlantı") { d ->
        fun sec(ad: String, alt: String, f: () -> Unit) = addView(satirYazi(ad, alt) { d.dismiss(); f() })
        sec("Wi-Fi ile bağlan", "Önerilen: gecikmesiz, Türkçe yazı ve kısayollar çalışır") { btMod = false; hid.kes(); tv.baglan() }
        sec("Bluetooth ile bağlan", "Yedek: biraz gecikir, kısayol ve Türkçe harf yok") { tv.kapat(); if (btBaslat()) cihazSec() }
        sec("TV adresini elle gir", "TV kendiliğinden bulunamıyorsa") { adresGir() }
        sec("Nasıl bağlanırım?", "İlk kurulum adımları") { yardim() }
    }
    private fun adresGir() = alttan("TV adresi") { d ->
        val giris = EditText(context).apply { setSingleLine(); inputType = InputType.TYPE_CLASS_PHONE; textSize = 19f; setTextColor(Color.WHITE); setHintTextColor(0x80FFFFFF.toInt()); hint = "192.168.1.20"; background = kutu(dp(16), 0xFF0E1730.toInt(), MAVI, dp(2)); setPadding(dp(16), 0, dp(16), 0) }
        addView(giris, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(6) })
        addView(satirYazi("Bağlan", "TV'de: Ayarlar > Ağ ve İnternet > bağlı ağ > IP adresi") {
            val ip = TvBaglanti.yerelAdres(giris.text.toString())
            if (ip == null) mesaj("Yerel ağ adresi gir (örnek: 192.168.1.20)")
            else { btMod = false; hid.kes(); if (tv.baglan(ip)) d.dismiss() else mesaj("Bağlantı denemesi sürüyor, biraz sonra dene") }
        })
    }
    private fun yardim() = alttan("Nasıl bağlanırım?") { _ ->
        fun yaz(s: String, renk: Int = Color.WHITE, boy: Float = 14.5f) = addView(TextView(context).apply { text = s; textSize = boy; setTextColor(renk); setPadding(0, dp(8), 0, 0) })
        yaz("1. TV ile telefon aynı ağda olsun.")
        yaz("2. TV'de Ayarlar > Cihaz Tercihleri > Hakkında > Derleme numarası üstüne 7 kez bas.")
        yaz("3. Geliştirici seçenekleri içinde USB/ağ hata ayıklamayı aç.")
        yaz("4. Bağlanırken TV'de çıkan onay penceresinde izin ver.")
        yaz("Menü adları TV'ye göre değişebilir. Bazı TV'lerde ağ üzerinden (5555) bağlantı hiç olmayabilir.", SOLUK, 12.5f)
        yaz("Güvenlik: yalnız tanıdığın cihazı onayla, 5555 portunu internete açma. İşin bitince hata ayıklamayı kapatabilirsin.", SOLUK, 12.5f)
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
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); gelen(i) }

    /** Paylaş menüsünden gelen bağlantı TV'deki tarayıcıda açılır. */
    private fun gelen(i: Intent) {
        if (i.action == Intent.ACTION_SEND) { val a = Metin.adres(i.getStringExtra(Intent.EXTRA_TEXT)); i.action = null
            if (a == null) mesaj("Paylaşılanda bağlantı yok") else if (hid.adres(a)) mesaj("TV'de açılıyor") else { bekleyenAdres = a; mesaj("TV'ye bağlanınca açılacak") } }
        testKomutu(i)
    }
    /** Yalnızca debug derlemesinde: adb ile uçtan uca deneme. */
    private fun testKomutu(i: Intent) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        i.getStringExtra("anahtar")?.let { btMod = true; hid.wifiBaglan(i.getStringExtra("ip") ?: "127.0.0.1", i.getIntExtra("port", 0), it) }
        i.getStringExtra("uyg")?.let { getSharedPreferences("tv", 0).edit().putStringSet("uyg", it.split(",").toSet()).apply(); modSec(0) }
        i.getIntExtra("mod", -1).let { if (it >= 0) modSec(it) }; if (i.hasExtra("kol")) { yaris = !i.getBooleanExtra("kol", false); modSec(2) }
        i.getStringExtra("metin")?.let { hid.metin(it) }
        when (i.getStringExtra("test")) { "olc" -> hid.olc { Log.i("TVKOLC", "BITTI") }; "yaz" -> yaziAc(false); "ayar" -> ayarlar() }
    }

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

    // --- ekranlar ---
    private fun modSec(m: Int) {
        yaziKapat(); birakHepsi(); mod = m; val oyun = m == 2
        requestedOrientation = if (oyun) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        ust.visibility = if (oyun) View.GONE else View.VISIBLE; altMenu.visibility = ust.visibility; cubuklar(!oyun)
        sekmeler.forEachIndexed { i, t -> t.secili = i == m }
        direksiyon = null; govde.removeAllViews()
        govde.addView(when (m) { 0 -> kumanda(); 1 -> fare(); else -> if (yaris) yarisEkrani() else kolEkrani() }, FrameLayout.LayoutParams(-1, -1))
        sensorAyarla()
    }
    private fun cubuklar(goster: Boolean) {
        if (Build.VERSION.SDK_INT >= 30) window.insetsController?.let { if (goster) it.show(WindowInsets.Type.systemBars()) else { it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; it.hide(WindowInsets.Type.systemBars()) } }
        else @Suppress("DEPRECATION") kok.systemUiVisibility = if (goster) 0 else View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    }
    private fun birakHepsi() {
        havaFare = false; fareDugme = 0
        kol.dugme = 0; kol.x = 128; kol.y = 128; kol.z = 128; kol.rz = 128; kol.gaz = 0; kol.fren = 0; kol.hat = 0
        if (hid.hazir) { hid.tus(0); hid.medya(0); hid.fare(0, 0, 0); hid.kol(kol) }
    }
    private fun ustCubuk() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL; setPadding(dp(18), 0, dp(12), 0)
        nokta = View(context); durum = TextView(context).apply { text = "Başlıyor…"; setTextColor(SOLUK); textSize = 12.5f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; contentDescription = "Bağlantı seç"; defaultFocusHighlightEnabled = false; setOnClickListener { baglantiSec() }
            addView(TextView(context).apply { text = SpannableString("MYG Kumanda").apply { setSpan(android.text.style.ForegroundColorSpan(0xFF5DB2FF.toInt()), 4, 11, 0) }; textSize = 19f; typeface = ORTA; setTextColor(Color.WHITE) })
            addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; addView(nokta, LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(7) }); addView(durum) }) }, LinearLayout.LayoutParams(0, -1, 1f))
        addView(Tus(context, Simge.AYAR, "Ayarlar", 0) { if (!it) ayarlar() }, LinearLayout.LayoutParams(dp(44), dp(44)))
        // Yanlışlıkla kapanmasın diye basılı tutulur
        val kapa = Runnable { kok.tikla(true); if (btMod) { hid.medya(0x30); ui.postDelayed({ hid.medya(0) }, 80) } else tv.guc() }
        addView(Tus(context, Simge.GUC, "Televizyonu aç kapat, basılı tut", 0xFF7A2A22.toInt(), simgeBoy = 22) { if (it) { t0Guc = SystemClock.uptimeMillis(); ui.postDelayed(kapa, 450) } else { ui.removeCallbacks(kapa); if (SystemClock.uptimeMillis() - t0Guc < 450) mesaj("Aç/kapat için basılı tut") } }, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginStart = dp(8) })
    }
    private var t0Guc = 0L
    private fun medya(s: Simge, ad: String, k: Int, renk: Int = PANEL, boy: Int = 26) = Tus(this, s, ad, renk, simgeBoy = boy) { hid.medya(if (it) k else 0) }
    private fun hap(vararg v: View) = LinearLayout(this).apply { background = kutu(dp(31), PANEL); v.forEach { addView(it, LinearLayout.LayoutParams(0, -1, 1f)) } }
    private fun yaziCubugu() = TextView(this).apply { text = "TV'ye yaz…"; textSize = 15f; setTextColor(0xFFB9C8E4.toInt()); gravity = Gravity.CENTER_VERTICAL; setPadding(dp(20), 0, dp(16), 0); background = kutu(dp(26), 0xFF121B31.toInt(), 0x40FFFFFF, dp(1))
        setCompoundDrawablesWithIntrinsicBounds(SimgeResim(Simge.KLAVYE, dp(24), 0xFF6DBAFF.toInt()), null, null, null); compoundDrawablePadding = dp(12); setOnClickListener { tikla(); yaziAc(false) } }

    private fun kumanda(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), 0, dp(18), dp(6)); clipChildren = false
        addView(kisayollar(), LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(4) })
        addView(FrameLayout(context).apply { clipChildren = false; val kodlar = intArrayOf(0x52, 0x4F, 0x51, 0x50)
            addView(Halka(context) { n, b -> hid.tus(if (!b) 0 else if (n == Halka.TAMAM) 0x28 else kodlar[n]) }, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(8), dp(14), dp(8), dp(14)) }) }, LinearLayout.LayoutParams(-1, 0, 1f))
        addView(LinearLayout(context).apply { gravity = Gravity.CENTER; clipChildren = false
            fun koy(v: View) = addView(v, LinearLayout.LayoutParams(0, dp(66), 1f).apply { marginStart = dp(5); marginEnd = dp(5) })
            koy(Tus(context, Simge.GERI, "Geri", PANEL2, false, 25, true) { hid.medya(if (it) 0x224 else 0) }); koy(Tus(context, Simge.EV, "Ana ekran", PANEL2, false, 25, true) { hid.medya(if (it) 0x223 else 0) }); koy(Tus(context, Simge.MENU, "Menü", PANEL2, false, 25, true) { hid.medya(if (it) 0x40 else 0) }) })
        addView(LinearLayout(context).apply {
            addView(hap(medya(Simge.SES_KIS, "Sesi kıs", 0xEA, 0), medya(Simge.SESSIZ, "Sessiz", 0xE2, 0), medya(Simge.SES_AC, "Sesi aç", 0xE9, 0)), LinearLayout.LayoutParams(0, dp(60), 1f).apply { marginStart = dp(5); marginEnd = dp(5) })
            addView(hap(medya(Simge.GERI_SAR, "Geri sar", 0xB4, 0), medya(Simge.OYNAT, "Oynat ya da durdur", 0xCD, 0), medya(Simge.ILERI_SAR, "İleri sar", 0xB3, 0)), LinearLayout.LayoutParams(0, dp(60), 1f).apply { marginStart = dp(5); marginEnd = dp(5) }) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        addView(yaziCubugu(), LinearLayout.LayoutParams(-1, dp(50)).apply { setMargins(dp(5), dp(12), dp(5), dp(4)) })
    }
    /** TV'de kurulu uygulamalar; bilinenler önde ve renkli, kalanlar "Diğer" listesinde. */
    private fun kisayollar(): View {
        val hepsi = getSharedPreferences("tv", 0).getStringSet("uyg", emptySet())!!.associateBy { it.substringBefore('/') }
        val satir = LinearLayout(this)
        fun ekle(ad: String, renk: Int, f: () -> Unit) = satir.addView(Tus(this, null, ad, renk, false) { if (!it) f() }, LinearLayout.LayoutParams(dp(max(78, 30 + ad.length * 8)), -1).apply { marginEnd = dp(8) })
        for ((p, x) in BILINEN) hepsi[p]?.let { e -> ekle(x.first, x.second) { ac(x.first, e) } }
        val kalan = hepsi.filterKeys { k -> k !in BILINEN && k !in GIZLI }
        if (kalan.isNotEmpty()) ekle("Diğer", PANEL2) { alttan("TV'deki uygulamalar") { d -> kalan.entries.sortedBy { uygAdi(it.key) }.forEach { e -> addView(satirYazi(uygAdi(e.key), e.key) { d.dismiss(); ac(uygAdi(e.key), e.value) }) } } }
        if (satir.childCount == 0) return TextView(this).apply { text = "Uygulama kısayolları TV'ye bağlanınca burada çıkar"; setTextColor(SOLUK); textSize = 12.5f; gravity = Gravity.CENTER }
        return HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(5), 0, dp(5), 0); addView(satir, FrameLayout.LayoutParams(-2, -1)) }
    }
    private fun ac(ad: String, ekran: String) { mesaj(if (hid.uygulama(ekran)) "$ad açılıyor" else "Kısayol için Wi-Fi bağlantısı gerekli") }
    private fun uygAdi(p: String) = ADLAR[p] ?: (p.split('.').drop(1).filter { it !in setOf("android", "tv", "app", "google", "apps", "livingroom", "androidtv") }.ifEmpty { listOf(p) }.last()).replaceFirstChar { it.uppercase() }

    private fun fare(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(4), dp(18), dp(6)); clipChildren = false
        addView(Yuzey(context, dokunma, this@MainActivity), LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(dp(5), 0, dp(5), dp(10)) })
        addView(LinearLayout(context).apply { clipChildren = false
            addView(Tus(context, Simge.HAVA, "Hava faresi: basılı tut, telefonu oynat", 0xFF1A5FB8.toInt(), false, 28, true) { havaFare = it; artX = 0f; artY = 0f; sonGyro = 0; hava.havaBasla() }, LinearLayout.LayoutParams(0, dp(84), 2.2f).apply { marginStart = dp(5); marginEnd = dp(5) })
            addView(Tus(context, null, "TIK", 0xFFD9621A.toInt(), false) { fareDugme = if (it) 1 else 0; hid.fare(fareDugme, 0, 0) }, LinearLayout.LayoutParams(0, dp(84), 1f).apply { marginStart = dp(5); marginEnd = dp(5) }) })
        addView(LinearLayout(context).apply { clipChildren = false
            for (t in listOf(medya(Simge.GERI, "Geri", 0x224, PANEL2), medya(Simge.EV, "Ana ekran", 0x223, PANEL2), medya(Simge.SES_KIS, "Sesi kıs", 0xEA), medya(Simge.SES_AC, "Sesi aç", 0xE9), medya(Simge.OYNAT, "Oynat ya da durdur", 0xCD)))
                addView(t, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(5); marginEnd = dp(5) }) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        addView(yaziCubugu(), LinearLayout.LayoutParams(-1, dp(50)).apply { setMargins(dp(5), dp(10), dp(5), dp(4)) })
    }
    override fun tasi(dx: Float, dy: Float) {
        artX += dx; artY += dy
        val x = artX.toInt().coerceIn(-127, 127); val y = artY.toInt().coerceIn(-127, 127)
        if (x == 0 && y == 0) return
        artX -= x; artY -= y; hid.fareTasi(fareDugme, x, y)
    }
    override fun teker(n: Int) { hid.fare(fareDugme, 0, 0, n) }
    override fun tik() { hid.fare(1, 0, 0); ui.postDelayed({ hid.fare(0, 0, 0) }, 40) }
    override fun surukle(b: Boolean) { fareDugme = if (b) 1 else 0; hid.fare(fareDugme, 0, 0) }
    override fun geri() { hid.medya(0x224); ui.postDelayed({ hid.medya(0) }, 50) }

    // Android düğme sırası: A B C X Y Z L1 R1 L2 R2 SELECT START
    private fun d(ad: String, bit: Int, renk: Int = PANEL2, yuvarlak: Boolean = false) = Tus(this, null, ad, renk, yuvarlak) { kol.dugme = if (it) kol.dugme or (1 shl bit) else kol.dugme and (1 shl bit).inv(); hid.kol(kol) }
    private fun baklava() = Baklava(this, d("Y", 4, 0xFFB8860B.toInt(), true), d("B", 1, 0xFFB5352C.toInt(), true), d("A", 0, 0xFF2E8B57.toInt(), true), d("X", 3, 0xFF1A5FB8.toInt(), true))
    private fun simgeTus(s: Simge, ad: String, f: () -> Unit) = Tus(this, s, ad, PANEL, simgeBoy = 22) { if (!it) f() }
    private fun ortaSira(kipAdi: String, ek: View?) = LinearLayout(this).apply { gravity = Gravity.CENTER
        fun koy(v: View, en: Int) = addView(v, LinearLayout.LayoutParams(dp(en), dp(40)).apply { marginStart = dp(4); marginEnd = dp(4) })
        koy(simgeTus(Simge.KAPAT, "Oyundan çık") { modSec(0) }, 40); koy(d("Select", 10, PANEL), 66); koy(d("Start", 11, PANEL), 62); ek?.let { koy(it, 40) }
        koy(Tus(context, null, kipAdi, 0xFF1A5FB8.toInt(), false) { if (!it) { yaris = !yaris; modSec(2) } }, 66); koy(simgeTus(Simge.AYAR, "Ayarlar") { ayarlar() }, 40) }

    private fun yarisEkrani(): View = LinearLayout(this).apply {
        setPadding(dp(10), dp(10), dp(10), dp(10)); val w = Direksiyon(context).apply { aci = teker.aci }; direksiyon = w
        fun s(v: View, g: Float) = addView(v, LinearLayout.LayoutParams(0, -1, g).apply { marginStart = dp(6); marginEnd = dp(6) })
        s(Pedal(context, "FREN", 0xFFE0483C.toInt()) { kol.fren = it; hid.kolTasi(kol) }, 1f)
        s(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(d("L1", 6), LinearLayout.LayoutParams(-1, 0, 1f)); addView(d("L2", 8), LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) }) }, .7f)
        s(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(ortaSira("Kol", simgeTus(Simge.ORTALA, "Direksiyonu ortala") { teker.ortala(); mesaj("Direksiyon ortalandı") }), LinearLayout.LayoutParams(-1, -2)); addView(w, LinearLayout.LayoutParams(-1, 0, 1f)) }, 3.1f)
        s(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(d("R1", 7), LinearLayout.LayoutParams(-1, dp(52))); addView(baklava(), LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(6) }) }, 1.55f)
        s(Pedal(context, "GAZ", 0xFF2FA866.toInt()) { kol.gaz = it; hid.kolTasi(kol) }, 1f)
    }
    private fun kolEkrani(): View = FrameLayout(this).apply {
        setPadding(dp(14), dp(10), dp(14), dp(10)); clipChildren = false
        fun koy(v: View, en: Int, boy: Int, g: Int, x: Int = 0, y: Int = 0) = addView(v, FrameLayout.LayoutParams(dp(en), dp(boy), g).apply { if (g and Gravity.END == Gravity.END) marginEnd = dp(x) else marginStart = dp(x); if (g and Gravity.BOTTOM == Gravity.BOTTOM) bottomMargin = dp(y) else topMargin = dp(y) })
        val sag = Gravity.TOP or Gravity.END; val sol = Gravity.TOP or Gravity.START
        koy(Tus(context, null, "L2", PANEL2, false) { kol.fren = if (it) 255 else 0; hid.kol(kol) }, 84, 48, sol); koy(d("L1", 6), 84, 48, sol, 92)
        koy(Tus(context, null, "R2", PANEL2, false) { kol.gaz = if (it) 255 else 0; hid.kol(kol) }, 84, 48, sag); koy(d("R1", 7), 84, 48, sag, 92)
        addView(ortaSira("Yarış", null), FrameLayout.LayoutParams(-2, dp(48), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        koy(Cubuk(context) { x, y -> kol.x = x; kol.y = y; hid.kolTasi(kol) }, 176, 176, Gravity.BOTTOM or Gravity.START, 4, 48)
        koy(Halka(context, true) { n, b -> kol.hat = if (b) n + 1 else 0; hid.kol(kol) }, 132, 132, Gravity.BOTTOM or Gravity.START, 196, 2)
        koy(Cubuk(context) { x, y -> kol.z = x; kol.rz = y; hid.kolTasi(kol) }, 146, 146, Gravity.BOTTOM or Gravity.END, 196, 2)
        koy(baklava(), 176, 176, Gravity.BOTTOM or Gravity.END, 4, 48)
    }

    // --- TV'ye yazı ---
    private fun tvKlavye(acik: Boolean) {
        if (acik) { if (yazi == null && mod != 2 && ayar.getBoolean("otoYazi", true) && hasWindowFocus()) yaziAc(true) } else if (yaziOto) yaziKapat()
    }
    /** Yazdıkça TV'deki kutuya geçer; düzeltme ve silme de yansır. */
    private fun yaziAc(oto: Boolean) {
        if (yazi != null) return
        if (!hid.hazir) { mesaj("Önce TV'ye bağlan"); return }
        yaziOto = oto; var eski = ""; var gonderilecek: Runnable? = null
        val kutuYazi = EditText(this).apply { setSingleLine(); textSize = 19f; setTextColor(Color.WHITE); setHintTextColor(0x80FFFFFF.toInt()); hint = "Yazdıkça TV'de görünür"; background = kutu(dp(16), 0xFF0E1730.toInt(), MAVI, dp(2)); setPadding(dp(16), 0, dp(16), 0)
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING; inputType = InputType.TYPE_CLASS_TEXT; filters = arrayOf(InputFilter.LengthFilter(1500)) }
        fun yolla() { gonderilecek?.let { ui.removeCallbacks(it) }; gonderilecek = null; val yeni = kutuYazi.text.toString(); val f = Metin.fark(eski, yeni); eski = yeni; if (f.isNotEmpty()) hid.metin(f) }
        fun enter() { yolla(); hid.metin("\n"); eski = ""; kutuYazi.setText(""); yaziKapat() }
        kutuYazi.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}; override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { gonderilecek?.let { ui.removeCallbacks(it) }; gonderilecek = Runnable { yolla() }.also { ui.postDelayed(it, 90) } } })
        kutuYazi.setOnEditorActionListener { _, _, e -> if (e == null || e.action == KeyEvent.ACTION_DOWN) enter(); true }
        val kart = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = kutu(dp(24), 0xFF18223B.toInt(), 0x33FFFFFF, dp(1)); setPadding(dp(16), dp(12), dp(16), dp(14)); isClickable = true
            addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; addView(TextView(context).apply { text = "TV'ye yaz"; textSize = 16f; typeface = ORTA; setTextColor(Color.WHITE) }, LinearLayout.LayoutParams(0, -2, 1f)); addView(Tus(context, Simge.KAPAT, "Kapat", 0, simgeBoy = 20) { if (!it) yaziKapat() }, LinearLayout.LayoutParams(dp(38), dp(38))) })
            addView(kutuYazi, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(6) })
            addView(LinearLayout(context).apply { fun koy(v: View, g: Float) = addView(v, LinearLayout.LayoutParams(0, dp(46), g).apply { marginEnd = dp(8) })
                koy(Tus(context, null, "TV'dekini temizle", PANEL2, false) { if (!it) { gonderilecek?.let { r -> ui.removeCallbacks(r) }; eski = ""; kutuYazi.setText(""); gonderilecek?.let { r -> ui.removeCallbacks(r) }; hid.metin(Metin.TEMIZLE.toString()) } }, 1.5f)
                koy(Tus(context, Simge.SIL, "Sil", PANEL2, false, 24) { if (!it) { val t = kutuYazi.text; if (t.isNotEmpty()) t.delete(t.length - 1, t.length) else hid.metin("\b") } }, .6f)
                addView(Tus(context, null, "Ara", 0xFF1A74E0.toInt(), false) { if (!it) enter() }, LinearLayout.LayoutParams(0, dp(46), 1f)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            if (!hid.wifi) addView(TextView(context).apply { text = "Bluetooth'ta ş, ğ, ı gibi harfler s, g, i olarak gider"; setTextColor(SOLUK); textSize = 12f; setPadding(0, dp(8), 0, 0) })
        }
        val perde = FrameLayout(this).apply { setBackgroundColor(0x99050914.toInt()); setOnClickListener { yaziKapat() }; addView(kart, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { setMargins(dp(10), 0, dp(10), dp(10)) }); alpha = 0f; animate().alpha(1f).setDuration(140).start() }
        yazi = perde; kok.addView(perde, FrameLayout.LayoutParams(-1, -1)); kutuYazi.requestFocus()
        kutuYazi.postDelayed({ getSystemService(InputMethodManager::class.java).showSoftInput(kutuYazi, 0) }, 120)
    }
    private fun yaziKapat() { val y = yazi ?: return; yazi = null; yaziOto = false; getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(kok.windowToken, 0); kok.removeView(y) }

    // --- ayarlar ---
    private fun ayarOku() { dokunma.hiz = ayar.getInt("dokunma", 100); hava.hiz = ayar.getInt("hava", 100); teker.aci = ayar.getInt("aci", 45); titresim = ayar.getBoolean("titresim", true); serit = ayar.getBoolean("serit", true) }
    private fun ayarlar() = alttan("Ayarlar") { d ->
        fun kaydir(ad: String, anahtar: String, en: Int, cok: Int, ilk: Int, ek: String) { val y = TextView(context).apply { setTextColor(Color.WHITE); textSize = 15f }; fun yaz(n: Int) { y.text = "$ad: $ek$n".let { if (ek.isEmpty()) "$it°" else it } }; yaz(ilk); addView(y, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
            addView(SeekBar(context).apply { max = cok - en; progress = ilk - en; progressTintList = android.content.res.ColorStateList.valueOf(MAVI); thumbTintList = progressTintList; contentDescription = ad; setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(s: SeekBar, n: Int, b: Boolean) { yaz(n + en); ayar.edit().putInt(anahtar, n + en).apply(); ayarOku(); direksiyon?.aci = teker.aci }; override fun onStartTrackingTouch(s: SeekBar) {}; override fun onStopTrackingTouch(s: SeekBar) {} }) }, LinearLayout.LayoutParams(-1, dp(36))) }
        fun anahtar(ad: String, k: String) = addView(@Suppress("DEPRECATION") Switch(context).apply { text = ad; textSize = 15f; setTextColor(Color.WHITE); isChecked = ayar.getBoolean(k, true); setOnCheckedChangeListener { _, b -> ayar.edit().putBoolean(k, b).apply(); ayarOku() } }, LinearLayout.LayoutParams(-1, dp(46)))
        kaydir("Dokunmatik hızı", "dokunma", 30, 250, dokunma.hiz, "%"); kaydir("Hava faresi hızı", "hava", 30, 250, hava.hiz, "%"); kaydir("Direksiyonun tam kırıldığı açı", "aci", 20, 90, teker.aci, "")
        anahtar("TV'de yazı kutusu açılınca klavyeyi aç", "otoYazi"); anahtar("Telefonun ses tuşları TV'yi ayarlasın", "sesTusu"); anahtar("Tuşlarda titreşim", "titresim"); anahtar("Sağda kaydırma şeridi", "serit")
        val surum = "Kurulu sürüm 1.0.${Guncelleyici.kurulu(this@MainActivity)}"
        if (BuildConfig.SITE_SURUMU) addView(satirYazi("Güncelleme denetle", surum) { d.dismiss(); Guncelleyici.denetle(this@MainActivity, true) })
        else addView(TextView(context).apply { text = surum; textSize = 13f; setTextColor(Color.LTGRAY) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
    private fun alttan(baslik: String, doldur: LinearLayout.(Dialog) -> Unit) {
        val d = Dialog(this); val ic = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(22)); addView(TextView(context).apply { text = baslik; textSize = 19f; typeface = ORTA; setTextColor(Color.WHITE); setPadding(0, 0, 0, dp(6)) }); doldur(d) }
        d.requestWindowFeature(Window.FEATURE_NO_TITLE); d.setContentView(ScrollView(this).apply { background = GradientDrawable().apply { val r = dp(26).toFloat(); cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f); setColor(0xFF18223B.toInt()) }; addView(ic) })
        d.window?.apply { setBackgroundDrawable(ColorDrawable(0)); setGravity(Gravity.BOTTOM); setLayout(if (mod == 2) kok.dp(460) else -1, -2); setDimAmount(.55f); addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND); @Suppress("DEPRECATION") run { navigationBarColor = 0xFF18223B.toInt() } }
        d.show()
    }
    private fun satirYazi(ad: String, alt: String, f: () -> Unit) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = kutu(dp(16), PANEL2); setPadding(dp(16), dp(11), dp(16), dp(11)); setOnClickListener { tikla(); f() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }; addView(TextView(context).apply { text = ad; textSize = 15.5f; typeface = ORTA; setTextColor(Color.WHITE) }); addView(TextView(context).apply { text = alt; textSize = 12f; setTextColor(SOLUK) }) }

    // --- telefonun kendi tuşları ---
    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val k = when (e.keyCode) { KeyEvent.KEYCODE_VOLUME_UP -> 0xE9; KeyEvent.KEYCODE_VOLUME_DOWN -> 0xEA; else -> 0 }
        if (k != 0 && hid.hazir && ayar.getBoolean("sesTusu", true)) { if (e.repeatCount == 0) hid.medya(if (e.action == KeyEvent.ACTION_DOWN) k else 0); return true }
        return super.dispatchKeyEvent(e)
    }
    @Deprecated("Android istiyor") override fun onBackPressed() { if (yazi != null) yaziKapat() else if (mod != 0) modSec(0) else @Suppress("DEPRECATION") super.onBackPressed() }

    // --- sensör ---
    private fun sensorAyarla() {
        sensor.unregisterListener(this)
        val tip = when { mod == 1 -> Sensor.TYPE_GYROSCOPE; mod == 2 && yaris -> Sensor.TYPE_GRAVITY; else -> return }
        sensor.getDefaultSensor(tip)?.let { sensor.registerListener(this, it, 10_000) }
    }
    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_GYROSCOPE) {
            if (!havaFare) return
            // Hız x süre: örnekleme sıklığı değişse de hassasiyet aynı kalır
            val dt = if (sonGyro == 0L) 0f else ((e.timestamp - sonGyro) / 1e9f).coerceAtMost(.05f); sonGyro = e.timestamp
            val (x, y) = hava.hava(e.values[2], e.values[0], dt); tasi(x, y)
        } else {
            val x = teker.direksiyon(e.values[1], e.values[0])
            if (abs(x - kol.x) >= 2) { kol.x = x; direksiyon?.deger = x; hid.kolTasi(kol) }
        }
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    override fun onResume() {
        super.onResume(); sensorAyarla()
        if (!btMod) tv.baglan()
        else if (!hid.wifi && izinler().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } && adaptor.isEnabled) hid.basla()
    }
    override fun onPause() { birakHepsi(); sensor.unregisterListener(this); super.onPause() }
    override fun onDestroy() { unregisterReceiver(alici); tv.kapat(); hid.kapat(); super.onDestroy() }

    companion object {
        /** Yardım kendiliğinden oturum başına bir kez açılır. */
        private var yardimAcildi = false
        val TV_SINIF = setOf(BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR, BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER, BluetoothClass.Device.AUDIO_VIDEO_SET_TOP_BOX)
        private fun r(n: Long) = n.toInt()
        val BILINEN = linkedMapOf("com.google.android.youtube.tv" to ("YouTube" to r(0xFFC4161C)), "com.mygtech.orbit" to ("Orbit" to r(0xFF1766C9)), "com.netflix.ninja" to ("Netflix" to r(0xFF8F0A12)), "com.disney.disneyplus" to ("Disney+" to r(0xFF123A86)),
            "com.amazon.amazonvideo.livingroom" to ("Prime" to r(0xFF0A62C4)), "com.trt.tabii.android" to ("tabii" to r(0xFF0A8F5B)), "com.trt.tabii.androidtv" to ("tabii" to r(0xFF0A8F5B)), "com.wbd.stream" to ("HBO Max" to r(0xFF45208C)), "com.hbo.hbonow" to ("HBO Max" to r(0xFF45208C)),
            "com.google.android.youtube.tvkids" to ("YT Kids" to r(0xFFC23A2B)), "com.google.android.youtube.tvmusic" to ("YT Müzik" to r(0xFF9C1420)), "com.spotify.tv.android" to ("Spotify" to r(0xFF14803C)), "com.exxen.android" to ("Exxen" to r(0xFF8A6A00)))
        val ADLAR = mapOf("com.android.tv.settings" to "TV ayarları", "com.android.vending" to "Play Store", "com.google.android.play.games" to "Play Oyunlar", "com.google.android.videos" to "Google TV", "com.mediatek.wwtv.mediaplayer" to "USB medya oynatıcı", "com.internet.tvbrowser" to "Vestel tarayıcı")
        val GIZLI = setOf("com.mygtech.mygtv", "com.mediatek.wwtv.tvcenter", "com.vestel.tv.eib", "com.vestel.tv.speedup", "com.google.android.tvlauncher", "com.google.android.apps.tv.launcherx")
    }
}

/** Alt menü sekmesi. */
@SuppressLint("ViewConstructor")
class Sekme(c: Context, private val simge: Simge, private val ad: String, f: () -> Unit) : View(c) {
    var secili = false; set(v) { field = v; isSelected = v; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = ORTA }
    init { contentDescription = ad; isClickable = true; setOnClickListener { tikla(); f() } }
    override fun onDraw(k: Canvas) { val o = resources.displayMetrics.density; val cx = width / 2f; if (secili) { p.color = 0x401E90FF; k.drawRoundRect(cx - 32 * o, 4 * o, cx + 32 * o, 34 * o, 15 * o, 15 * o, p) }
        Cizer.ciz(k, simge, cx, 19 * o, 23 * o, if (secili) 0xFF7CC4FF.toInt() else SOLUK); p.textSize = 11.5f * o; p.color = if (secili) Color.WHITE else SOLUK; k.drawText(ad, cx, 49 * o, p) }
}
class SimgeResim(private val s: Simge, private val boy: Int, private val renk: Int) : android.graphics.drawable.Drawable() {
    override fun getIntrinsicWidth() = boy; override fun getIntrinsicHeight() = boy; override fun draw(c: Canvas) = Cizer.ciz(c, s, bounds.exactCenterX(), bounds.exactCenterY(), boy.toFloat(), renk)
    override fun setAlpha(a: Int) {}; override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Android istiyor") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
/** Üst, sağ, alt, sol dizilen dört düğme. */
@SuppressLint("ViewConstructor")
class Baklava(c: Context, private vararg val t: View) : ViewGroup(c) {
    init { t.forEach { addView(it) }; clipChildren = false }
    override fun onMeasure(w: Int, h: Int) { setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); val b = MeasureSpec.makeMeasureSpec((min(measuredWidth, measuredHeight) * .37f).toInt(), MeasureSpec.EXACTLY); t.forEach { it.measure(b, b) } }
    override fun onLayout(d: Boolean, l: Int, tt: Int, r: Int, b: Int) { val s = min(r - l, b - tt); val y = (s * .185f).toInt(); val u = (s * .315f).toInt(); val cx = (r - l) / 2; val cy = (b - tt) / 2
        for ((i, x) in listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0).withIndex()) { val mx = cx + x.first * u; val my = cy + x.second * u; t[i].layout(mx - y, my - y, mx + y, my + y) } }
}
