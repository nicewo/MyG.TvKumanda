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
class TvBaglanti(private val ctx: Context, private val hid: Hid, private val durum: (String) -> Unit, private val olmadi: () -> Unit, private val uygulamalar: () -> Unit) {
    private val ayar = ctx.getSharedPreferences("tv", 0)
    private val mesgul = AtomicBoolean(false)
    private var adb: Dadb? = null

    fun baglan() {
        if (hid.wifiCanli() || !mesgul.compareAndSet(false, true)) return
        Thread({
            try { kur() }
            catch (e: Exception) { Log.w(Hid.TAG, "wifi kurulum", e); kapat(); durum(e.message ?: "Bağlanamadı"); olmadi() }
            finally { mesgul.set(false) }
        }, "tv-kur").start()
    }

    private fun kur() {
        hid.wifiKapat(); runCatching { adb?.close() }; adb = null
        durum("TV aranıyor…")
        val kayitli = ayar.getString("ip", null)
        val ip = kayitli?.takeIf { acik(it) } ?: ara() ?: error("TV bulunamadı (TV açık, aynı ağda mı?)")
        check(acik(ip)) { "TV'de ağ üzerinden hata ayıklama kapalı" }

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

    fun kapat() { hid.wifiKapat(); val a = adb; adb = null; if (a != null) Thread { runCatching { a.close() } }.start() }

    companion object { const val ADB = 5555; const val CIKIS = 3 }
}
