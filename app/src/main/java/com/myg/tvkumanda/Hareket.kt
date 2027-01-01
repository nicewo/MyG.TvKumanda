package com.myg.tvkumanda

import kotlin.math.*

/** Kaydırma şeridi hesabı; uzaklık dp, süre ms. Parmak aşağı giderse adım eksi (sayfa aşağı). */
class Kaydirma {
    private var birikim = 0f; private var v = 0f; private var sure = 0L
    var kayiyor = false; private set

    fun basla() { birikim = 0f; v = 0f; dur() }
    fun dur() { kayiyor = false }
    /** Sürüklemede parmağın [dy] hareketi → teker adımı. */
    fun surukle(dy: Float, dt: Long): Int {
        val anlik = dy / max(1L, dt); v = if (v == 0f) anlik else v * .4f + anlik * .6f
        return ekle(dy)
    }
    /** Parmak kalktı; [bekleme] son hareketten beri geçen süre. Kayma başlarsa true. */
    fun birak(bekleme: Long): Boolean { sure = 0; kayiyor = bekleme < 80 && abs(v) >= .4f; return kayiyor }
    /** Bırakıldıktan sonraki kayma: yavaşlar, en çok 800 ms sürer. */
    fun kay(dt: Long): Int {
        if (!kayiyor) return 0
        val d = dt.coerceIn(0L, 800 - sure); sure += d; val n = ekle(v * d); v *= exp(-d / 250f)
        if (sure >= 800 || abs(v) < .1f) kayiyor = false
        return n
    }
    private fun ekle(dy: Float): Int {
        birikim += dy * (1 + (abs(v) - .3f) / .6f).coerceIn(1f, 3f)
        val n = (birikim / ADIM).toInt(); birikim -= n * ADIM; return -n
    }
    companion object { const val ADIM = 18f }
}

/** Jiroskop ve dokunma hesapları; ekrandan bağımsızdır. */
class Hareket {
    /** Yüzde: 30..250. */
    var hiz = 100; set(v) { field = v.coerceIn(30, 250) }
    /** Direksiyonun tam kırıldığı açı: 20..90 derece. */
    var aci = 45; set(v) { field = v.coerceIn(20, 90) }
    private var merkez = 0f; private var sonAci = 0f; private var fx = 0f; private var fy = 0f

    fun havaBasla() { fx = 0f; fy = 0f }
    /** rad/s → nokta. El titremesi yumuşatılır, hızlı harekette gecikme eklenmez. */
    fun hava(gz: Float, gx: Float, dt: Float): Pair<Float, Float> {
        fun olu(v: Float) = if (abs(v) < .02f) 0f else v
        val x = -olu(gz); val y = -olu(gx); val a = (0.35f + hypot(x, y) * 0.9f).coerceAtMost(1f)
        fx += (x - fx) * a; fy += (y - fy) * a
        val k = 1100f * hiz / 100 * dt; return fx * k to fy * k
    }
    /** Hızlı sürükleme daha uzağa götürür, yavaş sürükleme ince ayardır. */
    fun dokun(d: Float, hizDp: Float): Float = d * hiz / 100 * (0.7f + (hizDp / 900f).coerceIn(0f, 1.6f))

    fun direksiyon(y: Float, x: Float): Int {
        sonAci = atan2(y, x) * 180 / PI.toFloat(); var a = sonAci - merkez; if (a > 180) a -= 360; if (a < -180) a += 360
        return (128 + a / aci * (if (a < 0) 128 else 127)).roundToInt().coerceIn(0, 255)
    }
    fun ortala() { merkez = sonAci }
}
