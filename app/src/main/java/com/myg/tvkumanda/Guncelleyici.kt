package com.myg.tvkumanda

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

private const val SON_SURUM = "https://api.github.com/repos/nicewo/MyG.TvKumanda/releases/latest"
private const val APK_ADI = "myg-tv-kumanda.apk"
private const val DENETIM_ARASI = 6 * 60 * 60 * 1000L

/** "build-42" -> 42; başka her etiket null. */
fun surumCoz(etiket: String): Int? = Regex("build-(\\d+)").matchEntire(etiket)?.groupValues?.get(1)?.toIntOrNull()

/** versionCode 1 yerel derlemedir: imzası farklı olduğu için Release üstüne kurulamaz. */
fun guncellemeVarMi(uzak: Int, kurulu: Int) = kurulu > 1 && uzak > kurulu

/** İndirme ve her yönlendirme için: yalnızca https, yalnızca GitHub. */
fun adresUygun(adres: String): Boolean {
    val u = runCatching { URI(adres) }.getOrNull() ?: return false
    val host = u.host?.lowercase() ?: return false
    return u.scheme.equals("https", true) && u.userInfo == null && (u.port == -1 || u.port == 443) &&
        (host == "github.com" || host == "api.github.com" || host.endsWith(".githubusercontent.com"))
}

/** GitHub Release'ten güncelleme: açılışta 6 saatte bir bakar, onayla indirir, özeti (sha256) doğrular, kurar. */
object Guncelleyici {
    private val mesgul = AtomicBoolean(false)
    private var acik = false
    private class Surum(val no: Int, val adres: String, val boyut: Long, val ozet: String?)

    fun kurulu(c: Context) = c.packageManager.getPackageInfo(c.packageName, 0).longVersionCode.toInt()

    fun denetle(a: Activity, elle: Boolean = false) {
        val kurulu = kurulu(a)
        if (kurulu <= 1) { if (elle) mesaj(a, "Yerel derleme: güncelleme denetlenmez"); return }
        val ayar = a.getSharedPreferences("guncelleme", 0); val simdi = System.currentTimeMillis(); val son = ayar.getLong("son", 0)
        if (!elle && simdi >= son && simdi - son < DENETIM_ARASI) return
        if (!mesgul.compareAndSet(false, true)) return
        Thread {
            try {
                val s = sonSurum()
                if (s != null && guncellemeVarMi(s.no, kurulu)) a.runOnUiThread { sor(a, s) }
                else { ayar.edit().putLong("son", simdi).apply(); if (elle) mesaj(a, "Uygulama güncel (1.0.$kurulu)") }
            } catch (e: Exception) { if (elle) mesaj(a, "Denetlenemedi: ${e.message}") }
            finally { mesgul.set(false) }
        }.start()
    }

    private fun sor(a: Activity, s: Surum) {
        if (acik || a.isFinishing || a.isDestroyed) return
        acik = true
        AlertDialog.Builder(a).setTitle("Yeni sürüm: 1.0.${s.no}").setMessage("İndirilip kurulsun mu? Uygulama kapanıp güncellenir.")
            .setPositiveButton("Güncelle") { _, _ -> guncelle(a, s) }
            // "Sonra" ya da geri: 6 saat sonra yeniden sorar; cevaplanmadan kapanırsa ilk açılışta
            .setNegativeButton("Sonra") { d, _ -> d.cancel() }
            .setOnCancelListener { a.getSharedPreferences("guncelleme", 0).edit().putLong("son", System.currentTimeMillis()).apply() }
            .setOnDismissListener { acik = false }.show()
    }

    private fun guncelle(a: Activity, s: Surum) {
        if (!a.packageManager.canRequestPackageInstalls()) {
            mesaj(a, "Bu uygulamaya yükleme izni ver, sonra yeniden aç")
            a.getSharedPreferences("guncelleme", 0).edit().remove("son").apply()
            runCatching { a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${a.packageName}"))) }
                .onFailure { runCatching { a.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) } }
            return
        }
        if (!mesgul.compareAndSet(false, true)) return
        mesaj(a, "Güncelleme indiriliyor…")
        val c = a.applicationContext
        Thread {
            val dosya = File(c.cacheDir, "guncelleme.apk")
            try { indir(s, dosya); kur(c, dosya) }
            catch (e: Exception) { mesaj(a, "Güncellenemedi: ${e.message ?: e.javaClass.simpleName}") }
            finally { dosya.delete(); mesgul.set(false) }
        }.start()
    }

    private fun mesaj(a: Activity, s: String) = a.runOnUiThread { Toast.makeText(a.applicationContext, s, Toast.LENGTH_LONG).show() }

    private fun sonSurum(): Surum? {
        val b = baglan(SON_SURUM) ?: return null
        try {
            val j = JSONObject(b.inputStream.bufferedReader().use { it.readText() })
            val no = surumCoz(j.getString("tag_name")) ?: return null
            val ekler = j.getJSONArray("assets")
            val ek = (0 until ekler.length()).map { ekler.getJSONObject(it) }.firstOrNull { it.getString("name") == APK_ADI } ?: return null
            return Surum(no, ek.getString("browser_download_url"), ek.getLong("size"), if (ek.isNull("digest")) null else ek.getString("digest"))
        } finally { b.disconnect() }
    }

    /** Yönlendirmeleri elle izler, her adresi denetler. 404'te null. */
    private fun baglan(ilk: String): HttpURLConnection? {
        var adres = ilk
        repeat(6) {
            if (!adresUygun(adres)) throw IOException("İzin verilmeyen adres")
            val b = URL(adres).openConnection() as HttpURLConnection
            b.instanceFollowRedirects = false; b.connectTimeout = 10_000; b.readTimeout = 30_000
            b.setRequestProperty("User-Agent", "MyG.TvKumanda")
            val kod = b.responseCode
            if (kod == 200) return b
            val hedef = b.getHeaderField("Location"); b.disconnect()
            if (kod == 404) return null
            if (kod !in listOf(301, 302, 303, 307, 308) || hedef == null) throw IOException("HTTP $kod")
            adres = URL(URL(adres), hedef).toString()
        }
        throw IOException("Çok fazla yönlendirme")
    }

    private fun indir(s: Surum, dosya: File) {
        val beklenen = s.ozet?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:") ?: throw IOException("Dosya özeti yok")
        val ozet = MessageDigest.getInstance("SHA-256"); var toplam = 0L
        val b = baglan(s.adres) ?: throw IOException("Dosya bulunamadı")
        try {
            b.inputStream.use { g -> dosya.outputStream().use { k ->
                val t = ByteArray(64 * 1024)
                while (true) {
                    val n = g.read(t); if (n < 0) break
                    toplam += n; if (toplam > s.boyut) throw IOException("Dosya boyutu tutmuyor")
                    k.write(t, 0, n); ozet.update(t, 0, n)
                }
            } }
        } finally { b.disconnect() }
        if (toplam != s.boyut || !ozet.digest().joinToString("") { "%02x".format(it) }.equals(beklenen, true)) throw IOException("Dosya doğrulanamadı")
    }

    private fun kur(c: Context, dosya: File) {
        val y = c.packageManager.packageInstaller
        y.mySessions.forEach { runCatching { y.abandonSession(it.sessionId) } }
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        p.setAppPackageName(c.packageName)
        // İlk güncelleme onay ister; sonrakileri Android izin verirse sormadan kurar
        if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val no = y.createSession(p)
        try {
            y.openSession(no).use { o ->
                o.openWrite(APK_ADI, 0, dosya.length()).use { k -> dosya.inputStream().use { it.copyTo(k) }; o.fsync(k) }
                val bayrak = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                o.commit(PendingIntent.getBroadcast(c, no, Intent(c, KurulumAlicisi::class.java), bayrak).intentSender)
            }
        } catch (e: Exception) { runCatching { y.abandonSession(no) }; throw e }
    }
}

class KurulumAlicisi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val onay = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                runCatching { c.startActivity(onay.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> Toast.makeText(c, "Kurulum başarısız: ${i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}", Toast.LENGTH_LONG).show()
        }
    }
}
