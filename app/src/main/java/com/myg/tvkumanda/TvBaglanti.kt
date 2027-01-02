package com.myg.tvkumanda

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File
import java.security.SecureRandom
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * TV'deki alıcıyı (Sunucu) ağ üzerinden ADB ile başlatır, sonra Hid'i ona bağlar.
 * ADB oturumu açık kaldıkça alıcı yaşar; uygulama kapanınca alıcı da kapanır.
 */
class TvBaglanti(private val ctx: Context, private val hid: Hid, private val durum: (String) -> Unit, private val olmadi: (yardim: Boolean) -> Unit, private val uygulamalar: () -> Unit) {
    private val ayar = ctx.getSharedPreferences("tv", 0)
    private val mesgul = AtomicBoolean(false)
    private var adb: Dadb? = null

    /** TV'ye hiç ulaşılamadı: kurulum yardımı işe yarayabilir. */
    private class Ulasilamadi(mesaj: String) : Exception(mesaj)

    /** [elle] verilirse yalnız o adres denenir, açık bağlantı olsa da yenisi kurulur. Başka deneme sürüyorsa false. */
    fun baglan(elle: String? = null): Boolean {
        if ((elle == null && hid.wifiCanli()) || !mesgul.compareAndSet(false, true)) return false
        Thread({
            try { kur(elle) }
            catch (e: Exception) { hata(e) }
            finally { mesgul.set(false) }
        }, "tv-kur").start()
        return true
    }

    private fun hata(e: Exception) { Log.w(Hid.TAG, "wifi kurulum", e); kopar(); durum(e.message ?: "Bağlanamadı"); olmadi(e is Ulasilamadi) }

    private val gucte = AtomicBoolean(false)
    @Volatile private var iptal = 0

    /** Güç tuşu (Wi-Fi): TV açıksa aç/kapat, uyuyorsa ağdan uyandırır. */
    fun guc() {
        if (!gucte.compareAndSet(false, true)) return
        val no = iptal
        Thread({
            var kilit = false
            try {
                // Açılıştaki bağlantı denemesi sürüyorsa bitmesini bekle
                while (no == iptal && !kilit) { kilit = mesgul.compareAndSet(false, true); if (!kilit) Thread.sleep(200) }
                if (kilit) gucIsle(no)
            }
            catch (e: Exception) { hata(e) }
            finally { if (kilit) mesgul.set(false); gucte.set(false) }
        }, "tv-guc").start()
    }

    private fun gucIsle(no: Int) {
        val ip = ayar.getString("ip", null)
        // Ölü soket canlı görünebilir; karar TV'nin ADB portuna göre verilir
        if (ip != null && acik(ip)) {
            if (hid.wifiCanli()) { hid.medya(0x30); Thread.sleep(80); hid.medya(0); return }
        } else {
            val mac = ayar.getString("mac", null)?.let { Uyandir.macCoz(it) }
            if (ip == null || mac == null) { durum("Önce TV açıkken bir kez bağlan"); return }
            durum("TV uyandırılıyor…")
            val son = System.nanoTime() + TimeUnit.SECONDS.toNanos(40)
            while (true) {
                if (no != iptal) return
                val bas = System.nanoTime()
                Uyandir.gonder(mac, ip)
                if (acik(ip)) break
                if (System.nanoTime() >= son) { durum("TV uyanmadı: fişi ve ağ bekleme ayarını kontrol et"); return }
                Thread.sleep((3000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - bas)).coerceAtLeast(0))
            }
        }
        if (no != iptal) return
        kur()
        // Power (0x30) değil: açık TV'yi kapatırdı
        if (no == iptal) adb?.shell("input keyevent KEYCODE_WAKEUP") else kopar()
    }

    private fun kur(elle: String? = null) {
        hid.wifiKapat(); runCatching { adb?.close() }; adb = null
        durum("TV aranıyor…")
        val kayitli = ayar.getString("ip", null)
        val ip = elle ?: kayitli?.takeIf { acik(it) } ?: ara() ?: throw Ulasilamadi("TV bulunamadı (TV açık, aynı ağda mı?)")
        if (!acik(ip)) throw Ulasilamadi(if (elle == null) "TV'de ağ üzerinden hata ayıklama kapalı" else "$ip yanıt vermiyor: adres yanlış veya hata ayıklama kapalı")

        val ozel = File(ctx.filesDir, "adbkey"); val acikAnahtar = File(ctx.filesDir, "adbkey.pub")
        if (!ozel.exists() || !acikAnahtar.exists()) AdbKeyPair.generate(ozel, acikAnahtar)
        durum("Bağlanıyor… TV sorarsa onayla")
        val a = Dadb.create(ip, ADB, AdbKeyPair.read(ozel, acikAnahtar), 3000, 60_000).also { adb = it }

        // Alıcı bu uygulamanın kendi APK'sinden çalışır; yalnızca sürüm değişince kopyalanır
        val bilgi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        // Yayın sürümünde dosya adı iki telefonda aynıdır, birbirininkini silip yeniden kopyalamazlar
        val surum = if (bilgi.longVersionCode > 1) bilgi.longVersionCode else bilgi.lastUpdateTime
        val uzak = "/data/local/tmp/mygtv-$surum.apk"
        if (!a.shell("ls $uzak").output.trim().endsWith(".apk") || a.shell("ls $uzak").exitCode != 0) {
            durum("TV hazırlanıyor…")
            a.shell("rm -f /data/local/tmp/mygtv-*.apk /data/local/tmp/tvk.apk")
            a.push(File(ctx.applicationInfo.sourceDir), uzak, 420 /* 0644 */, bilgi.lastUpdateTime)
        }
        val anahtar = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val tanim = Hid.TANIM.joinToString("") { "%02x".format(it) }
        val akis = a.openShell("CLASSPATH=$uzak exec app_process / com.myg.tvkumanda.Sunucu 0 $anahtar $tanim 2>&1")
        val cikti = StringBuilder()
        val hazir = Regex("HAZIR (\\d+);")
        while (!hazir.containsMatchIn(cikti)) {
            val p = akis.read()
            cikti.append(String(p.payload))
            check(p.id != CIKIS) { "TV alıcısı açılmadı: ${cikti.takeLast(120)}" }
        }
        hid.wifiBaglan(ip, hazir.find(cikti)!!.groupValues[1].toInt(), anahtar)
        ayar.edit().putString("ip", ip).apply()
        // Uyandırma (Wake-on-LAN) için MAC; okunamazsa eski kayıt kalır
        runCatching {
            Uyandir.arayuzMac(a.shell("ip addr").output, ip)?.takeIf { Uyandir.macCoz(it) != null }
                ?: a.shell("cat /sys/class/net/eth0/address").output.trim().takeIf { Uyandir.macCoz(it) != null }
        }.getOrNull()?.let { ayar.edit().putString("mac", it).apply() }
        // TV'de kurulu uygulamalar kısayol satırını doldurur
        runCatching { a.shell("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER").output.lines().map { it.trim() }.filter { Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+").matches(it) }.toSet() }
            .getOrNull()?.takeIf { it.isNotEmpty() && it != ayar.getStringSet("uyg", null) }?.let { ayar.edit().putStringSet("uyg", it).apply(); uygulamalar() }
    }

    private fun acik(ip: String) = runCatching { java.net.Socket().use { it.connect(java.net.InetSocketAddress(ip, ADB), 1500) } }.isSuccess

    /** IP değiştiyse Android TV kumanda servisinin duyurusundan bulur. */
    private fun ara(): String? {
        val nsd = ctx.getSystemService(NsdManager::class.java); val f = CompletableFuture<String>()
        val d = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(s: NsdServiceInfo) {
                @Suppress("DEPRECATION")
                nsd.resolveService(s, object : NsdManager.ResolveListener {
                    override fun onServiceResolved(r: NsdServiceInfo) { r.host?.hostAddress?.takeIf { ':' !in it }?.let { f.complete(it) } }
                    override fun onResolveFailed(r: NsdServiceInfo, e: Int) {}
                })
            }
            override fun onServiceLost(s: NsdServiceInfo) {}
            override fun onDiscoveryStarted(t: String) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onStartDiscoveryFailed(t: String, e: Int) { f.complete("") }
            override fun onStopDiscoveryFailed(t: String, e: Int) {}
        }
        nsd.discoverServices("_androidtvremote2._tcp", NsdManager.PROTOCOL_DNS_SD, d)
        return try { f.get(6, TimeUnit.SECONDS).ifEmpty { null } } catch (e: Exception) { null } finally { runCatching { nsd.stopServiceDiscovery(d) } }
    }

    /** Bağlantıyı kapatır ve süren uyandırma döngüsünü durdurur. */
    fun kapat() { iptal++; kopar() }

    private fun kopar() { hid.wifiKapat(); val a = adb; adb = null; if (a != null) Thread { runCatching { a.close() } }.start() }

    companion object {
        const val ADB = 5555; const val CIKIS = 3

        /** Elle girilen adres: yalnız yerel ağdaki (10/8, 172.16/12, 192.168/16) IPv4 kabul edilir, yoksa null. */
        fun yerelAdres(s: String): String? {
            val t = s.trim()
            // Baştaki sıfır bazı çözümleyicilerde sekizlik sayılır, kabul edilmez
            if (!Regex("((0|[1-9][0-9]{0,2})\\.){3}(0|[1-9][0-9]{0,2})").matches(t)) return null
            val (a, b, c, d) = t.split('.').map { it.toInt() }
            if (listOf(a, b, c, d).any { it > 255 }) return null
            return t.takeIf { a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168) }
        }
    }
}
