package com.myg.tvkumanda

import kotlin.math.*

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
