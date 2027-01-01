package com.myg.tvkumanda

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import java.util.concurrent.Executors

/** Telefonu Bluetooth klavye + medya + fare + oyun kolu olarak tanıtır. */
@SuppressLint("MissingPermission")
class Hid(private val ctx: Context, private val durum: (String) -> Unit) {
    private val adaptor = ctx.getSystemService(BluetoothManager::class.java).adapter
    private val hat = HandlerThread("hid-gonder", android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY).apply { start() }
    private val gonderici = Handler(hat.looper)
    private val isci = Executors.newSingleThreadExecutor()
    private var hid: BluetoothHidDevice? = null
    @Volatile private var kayitli = false
    private var aciliyor = false
    private var bekleyen: BluetoothDevice? = null
    @Volatile var bagli: BluetoothDevice? = null; private set

    private val geri = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(d: BluetoothDevice?, registered: Boolean) {
            kayitli = registered
            if (!registered) bagli = null
            bildir(if (registered) "HID hazır" else "HID kaydı yok")
            if (registered) bekleyen?.let { baglan(it) }
        }
        override fun onConnectionStateChanged(d: BluetoothDevice, state: Int) {
            bagli = if (state == BluetoothProfile.STATE_CONNECTED) d else null
            bildir(when (state) {
                BluetoothProfile.STATE_CONNECTED -> "Bluetooth ile bağlı"
                BluetoothProfile.STATE_CONNECTING -> "Bağlanıyor: ${d.name}"
                else -> "Bağlı değil"
            })
        }
        override fun onGetReport(d: BluetoothDevice, type: Byte, id: Byte, size: Int) {
            hid?.reportError(d, BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ)
        }
    }

    fun basla() {
        // Uygulama arka plana geçince Android kaydı siler; dönüşte yeniden kaydol
        if (hid != null) { if (!kayitli) kaydol(); return }
        if (aciliyor) return
        aciliyor = true
        val istendi = adaptor.getProfileProxy(ctx, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(p: Int, proxy: BluetoothProfile) {
                hid = proxy as BluetoothHidDevice
                aciliyor = false; kaydol()
            }
            override fun onServiceDisconnected(p: Int) { hid = null; kayitli = false; bagli = null; bildir("HID servisi koptu") }
        }, BluetoothProfile.HID_DEVICE)
        if (!istendi) bildir("Bu telefon HID desteklemiyor")
    }

    private fun kaydol() {
        val sdp = BluetoothHidDeviceAppSdpSettings("MyG TV Kumanda", "TV kumandasi ve oyun kolu", "MyG",
            BluetoothHidDevice.SUBCLASS1_COMBO, TANIM)
        val ok = hid?.registerApp(sdp, null, null, isci, geri) ?: false
        Log.i(TAG, "registerApp=$ok")
        if (!ok) bildir("HID kaydı reddedildi")
    }

    fun baglan(d: BluetoothDevice) {
        bekleyen = d
        if (!kayitli) return
        adaptor.cancelDiscovery()
        if (d.bondState != BluetoothDevice.BOND_BONDED) { bildir("Eşleşiyor: TV ve telefonda onayla"); Log.i(TAG, "createBond=${d.createBond()}") }
        else Log.i(TAG, "connect=${hid?.connect(d)}")
    }

    /** Wi-Fi'ye geçerken Bluetooth bağlantısını bırakır; TV iki kumanda görmesin. */
    fun kes() { bagli?.let { hid?.disconnect(it) } }
    fun kapat() { wifiKapat(); hat.quitSafely(); hid?.let { it.unregisterApp(); adaptor.closeProfileProxy(BluetoothProfile.HID_DEVICE, it) }; hid = null }

    /** Wi-Fi yolu: TV'deki Sunucu'ya ham HID raporu. Bağlıyken Bluetooth yerine bu kullanılır. */
    @Volatile private var soket: java.net.Socket? = null
    @Volatile private var sonYasam = 0L
    /** Arka planda dondurulduysa yaşam sinyali gecikir; o bağlantı TV tarafında kapanmıştır. */
    fun wifiCanli() = soket != null && SystemClock.elapsedRealtime() - sonYasam < 3500
    val hazir get() = soket != null || bagli != null
    fun wifiBaglan(ip: String, port: Int, anahtar: String) = gonderici.post {
        try {
            val s = java.net.Socket().apply { tcpNoDelay = true; connect(java.net.InetSocketAddress(ip, port), 2000); soTimeout = 3000 }
            s.getOutputStream().write(anahtar.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
            check(s.getInputStream().read() == 1) { "TV reddetti" }
            sonYasam = SystemClock.elapsedRealtime(); soket = s; bildir("Wi-Fi ile bağlı"); gonderici.postDelayed(yasam, 1000); s.soTimeout = 0; dinle(s)
        } catch (e: Exception) { Log.w(TAG, "wifi", e); bildir("Wi-Fi bağlanamadı: ${e.message}") }
    }
    /** TV'de yazı alanı açılıp kapanınca çağrılır. */
    var tvKlavye: (Boolean) -> Unit = {}
    private fun dinle(s: java.net.Socket) = Thread { runCatching { val g = s.getInputStream(); while (true) { val b = g.read(); if (b < 0) break; if (b == 0x10 || b == 0x11) tvKlavye(b == 0x11) } } }.apply { isDaemon = true }.start()
    private val yasam = object : Runnable { override fun run() { if (soket != null) { sonYasam = SystemClock.elapsedRealtime(); yaz(byteArrayOf(0)); gonderici.postDelayed(this, 1000) } } }
    private fun yaz(b: ByteArray) { try { soket?.getOutputStream()?.write(b) } catch (e: Exception) { wifiKapat(); bildir("Wi-Fi koptu") } }
    fun wifiKapat() { runCatching { soket?.close() }; soket = null; gonderici.removeCallbacks(yasam) }

    private fun gonder(id: Int, vararg v: Int): Boolean {
        if (soket != null) {
            val b = ByteArray(v.size + 2) { when (it) { 0 -> (v.size + 1).toByte(); 1 -> id.toByte(); else -> v[it - 2].toByte() } }
            return gonderici.post { yaz(b) }
        }
        val d = bagli ?: return false
        return hid?.sendReport(d, id, ByteArray(v.size) { v[it].toByte() }) ?: false
    }
    private fun komut(tur: Int, v: ByteArray): Boolean = soket != null && gonderici.post { yaz(byteArrayOf((v.size + 1).toByte(), tur.toByte()) + v) }
    val wifi get() = soket != null
    /** Wi-Fi'de her harf doğru gider. Bluetooth'ta yalnız klavye tuşları vardır, Türkçe harf en yakınına iner. */
    fun metin(s: String) {
        if (soket != null) { Metin.parcala(s).forEach { komut(0xF0, it) }; komut(0xF1, ByteArray(0)); return }
        gonderici.post { for (h in s) { val (k, shift) = Metin.tus(h) ?: continue; gonder(1, if (shift) 2 else 0, 0, k, 0, 0, 0, 0, 0); SystemClock.sleep(14); gonder(1, 0, 0, 0, 0, 0, 0, 0, 0); SystemClock.sleep(14) } }
    }
    fun uygulama(ekran: String) = komut(0xF2, ekran.toByteArray(Charsets.US_ASCII))
    fun adres(u: String): Boolean { if (soket == null) return false; Metin.parcala(u).forEach { komut(0xF3, it) }; return komut(0xF4, ByteArray(0)) }
    fun tus(kod: Int) = gonder(1, 0, 0, kod, 0, 0, 0, 0, 0)
    fun medya(kod: Int) = gonder(2, kod and 0xFF, kod shr 8)
    fun fare(dugme: Int, dx: Int, dy: Int, teker: Int = 0) =
        gonder(3, dugme, dx.coerceIn(-127, 127), dy.coerceIn(-127, 127), teker.coerceIn(-127, 127))
    fun kol(k: Kol) = gonder(4, k.dugme and 0xFF, k.dugme shr 8, k.x, k.y, k.z, k.rz, k.gaz, k.fren, k.hat)

    // Hareketler kuyruklanmaz: aralık dolana kadar birikir, hep en güncel hal tek raporda gider.
    private var bx = 0; private var by = 0; private var bDugme = 0
    private var bKol: Kol? = null
    private var planli = false; private var son = 0L
    @Synchronized fun fareTasi(dugme: Int, dx: Int, dy: Int) { bx += dx; by += dy; bDugme = dugme; planla() }
    @Synchronized fun kolTasi(k: Kol) { bKol = k; planla() }
    private fun planla() {
        if (planli) return
        planli = true
        gonderici.postAtTime({ bosalt() }, maxOf(SystemClock.uptimeMillis(), son + ARALIK))
    }
    private fun bosalt() {
        var x = 0; var y = 0; val d: Int; val k: Kol?
        synchronized(this) {
            planli = false; son = SystemClock.uptimeMillis()
            x = bx.coerceIn(-127, 127); y = by.coerceIn(-127, 127); bx -= x; by -= y; d = bDugme; k = bKol; bKol = null
            if (bx != 0 || by != 0) planla()
        }
        if (x != 0 || y != 0) fare(d, x, y)
        if (k != null) kol(k)
    }

    /** Gecikme ölçümü: gönderim anlarını günlüğe yazar, TV'deki getevent zamanlarıyla karşılaştırılır. */
    fun olc(bitti: () -> Unit) = Thread {
        fun not(a: String, i: Int) = Log.i("TVKOLC", "$a $i ${SystemClock.uptimeNanos() / 1000}")
        for (i in 1..12) { not("T", i); tus(0x47); Thread.sleep(30); tus(0); Thread.sleep(if (i < 7) 900 else 120) } // Scroll Lock: TV'de etkisiz
        Thread.sleep(1000)
        for (i in 1..150) { not("F", i); fare(0, if (i % 2 == 0) 1 else -1, 0); Thread.sleep(8) }
        Thread.sleep(1500)
        for (i in 1..100) { not("Y", i); fare(0, if (i % 2 == 0) 1 else -1, 0); Thread.sleep(16) }
        bitti()
    }.start()

    private fun bildir(s: String) { Log.i(TAG, s); durum(s) }

    companion object {
        const val TAG = "TVK"
        const val ARALIK = 12L
        val TANIM = (
            // 1: klavye
            "05010906A1018501050719E029E71500250175019508810295017508810195067508150025650507190029658100C0" +
            // 2: medya / sistem tuşları
            "050C0901A1018502150026FF0319002AFF03751095018100C0" +
            // 3: fare
            "05010902A10185030901A1000509190129031500250195037501810295017505810305010930093109381581257F750895038106C0C0" +
            // 4: oyun kolu: 16 düğme, 2 analog, gaz, fren, hat
            "05010905A101850405091901291015002501750195108102050109300931093209351500" +
            "26FF0075089504810205" + "0209C409C595028102" + "05010939150125083500463B016514750495018142650095018103C0"
            ).chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}

class Kol {
    var dugme = 0; var x = 128; var y = 128; var z = 128; var rz = 128; var gaz = 0; var fren = 0
    /** Yön tuşu: 0 boş, 1 yukarı, saat yönünde 8'e kadar. */
    var hat = 0
}
