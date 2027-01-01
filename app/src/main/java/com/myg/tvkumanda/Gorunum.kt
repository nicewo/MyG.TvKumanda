package com.myg.tvkumanda

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.view.*
import kotlin.math.*

const val MAVI = 0xFF1E90FF.toInt(); const val TURUNCU = 0xFFFF7A1A.toInt(); const val PANEL = 0xFF18223B.toInt(); const val PANEL2 = 0xFF22304F.toInt(); const val SOLUK = 0xFF93A3BF.toInt()
fun View.dp(n: Int) = (n * resources.displayMetrics.density).toInt()
val ORTA: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
fun kutu(r: Int, renk: Int, cizgi: Int = 0, kalin: Int = 0) = GradientDrawable().apply { cornerRadius = r.toFloat(); setColor(renk); if (kalin > 0) setStroke(kalin, cizgi) }
fun karis(a: Int, b: Int, t: Float): Int {
    fun kanal(s: Int): Int { val x = (a ushr s) and 255; val y = (b ushr s) and 255; return (x + (y - x) * t).toInt() shl s }
    return kanal(24) or kanal(16) or kanal(8) or kanal(0)
}
/** Ayarlardan kapatılabilir. */
var titresim = true
/** Dokunmatik yüzeyin sağındaki kaydırma şeridi. */
var serit = true
fun View.tikla(guclu: Boolean = false) { if (titresim) performHapticFeedback(if (guclu) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP) }

enum class Simge { GUC, GERI, EV, MENU, SES_AC, SES_KIS, SESSIZ, OYNAT, GERI_SAR, ILERI_SAR, KLAVYE, KUMANDA, DOKUN, KOL, AYAR, SIL, ENTER, HAVA, KAPAT, ORTALA, TAMAM }

/** 24 birimlik kutuya çizilen simgeler. */
object Cizer {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    fun ciz(c: Canvas, s: Simge, cx: Float, cy: Float, boy: Float, renk: Int) {
        c.save(); c.translate(cx - boy / 2, cy - boy / 2); c.scale(boy / 24, boy / 24); val y = Path(); p.color = renk; p.strokeWidth = 1.9f; p.style = Paint.Style.STROKE
        fun yol(vararg v: Float, kapali: Boolean = false, dolu: Boolean = false) { y.reset(); y.moveTo(v[0], v[1]); for (i in 2 until v.size step 2) y.lineTo(v[i], v[i + 1]); if (kapali) y.close(); p.style = if (dolu) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE; c.drawPath(y, p); p.style = Paint.Style.STROKE }
        fun hoparlor() { p.strokeWidth = 1.2f; yol(3.5f, 9.5f, 7f, 9.5f, 11.5f, 5.5f, 11.5f, 18.5f, 7f, 14.5f, 3.5f, 14.5f, kapali = true, dolu = true); p.strokeWidth = 1.9f }
        when (s) {
            Simge.GUC -> { c.drawArc(5f, 5.5f, 19f, 19.5f, -55f, 290f, false, p); c.drawLine(12f, 3.5f, 12f, 11.5f, p) }
            Simge.GERI -> { yol(9f, 5f, 4.5f, 9.5f, 9f, 14f); y.reset(); y.moveTo(5f, 9.5f); y.lineTo(14.5f, 9.5f); y.cubicTo(21f, 9.5f, 21f, 18.5f, 14.5f, 18.5f); y.lineTo(10f, 18.5f); c.drawPath(y, p) }
            Simge.EV -> { yol(3.8f, 11.5f, 12f, 4.3f, 20.2f, 11.5f); yol(6f, 10f, 6f, 19.5f, 18f, 19.5f, 18f, 10f) }
            Simge.MENU -> { for (i in 0..2) c.drawLine(5f, 7f + i * 5, 19f, 7f + i * 5, p) }
            Simge.SES_AC -> { c.drawLine(12f, 6f, 12f, 18f, p); c.drawLine(6f, 12f, 18f, 12f, p) }
            Simge.SES_KIS -> c.drawLine(6f, 12f, 18f, 12f, p)
            Simge.SESSIZ -> { hoparlor(); c.drawLine(15f, 9.5f, 20f, 14.5f, p); c.drawLine(20f, 9.5f, 15f, 14.5f, p) }
            Simge.OYNAT -> { p.strokeWidth = 1.2f; yol(4.5f, 6f, 13f, 12f, 4.5f, 18f, kapali = true, dolu = true); p.strokeWidth = 2.4f; c.drawLine(16.5f, 6.4f, 16.5f, 17.6f, p); c.drawLine(20.5f, 6.4f, 20.5f, 17.6f, p) }
            Simge.GERI_SAR -> { p.strokeWidth = 1.2f; yol(12f, 6.5f, 4f, 12f, 12f, 17.5f, kapali = true, dolu = true); yol(20f, 6.5f, 12f, 12f, 20f, 17.5f, kapali = true, dolu = true) }
            Simge.ILERI_SAR -> { p.strokeWidth = 1.2f; yol(4f, 6.5f, 12f, 12f, 4f, 17.5f, kapali = true, dolu = true); yol(12f, 6.5f, 20f, 12f, 12f, 17.5f, kapali = true, dolu = true) }
            Simge.KLAVYE -> { c.drawRoundRect(2.8f, 6f, 21.2f, 18f, 2.5f, 2.5f, p); for (i in 0..3) { c.drawPoint(6.6f + i * 3.6f, 9.8f, p) }; c.drawLine(8.5f, 14.3f, 15.5f, 14.3f, p) }
            Simge.KUMANDA -> { c.drawRoundRect(7.5f, 2.8f, 16.5f, 21.2f, 3.5f, 3.5f, p); c.drawCircle(12f, 8.2f, 1.9f, p); c.drawPoint(10.3f, 14f, p); c.drawPoint(13.7f, 14f, p); c.drawPoint(10.3f, 17.2f, p); c.drawPoint(13.7f, 17.2f, p) }
            Simge.DOKUN -> { c.drawRoundRect(4f, 3.5f, 20f, 20.5f, 3f, 3f, p); c.drawLine(4.5f, 15f, 19.5f, 15f, p); c.drawLine(12f, 15.5f, 12f, 20f, p) }
            Simge.KOL -> { y.moveTo(7.5f, 7f); y.lineTo(16.5f, 7f); y.cubicTo(20f, 7f, 21f, 11f, 21.5f, 15f); y.cubicTo(21.8f, 18f, 19f, 18.6f, 17.4f, 16.6f); y.lineTo(15.6f, 14.4f); y.lineTo(8.4f, 14.4f); y.lineTo(6.6f, 16.6f); y.cubicTo(5f, 18.6f, 2.2f, 18f, 2.5f, 15f); y.cubicTo(3f, 11f, 4f, 7f, 7.5f, 7f); y.close(); c.drawPath(y, p); c.drawLine(8f, 9.2f, 8f, 12.2f, p); c.drawLine(6.5f, 10.7f, 9.5f, 10.7f, p); c.drawPoint(15f, 11.8f, p); c.drawPoint(17f, 9.8f, p) }
            Simge.AYAR -> { for ((i, x) in listOf(9f, 15f, 7.5f).withIndex()) { val h = 6.5f + i * 5.5f; c.drawLine(4f, h, x - 2.2f, h, p); c.drawLine(x + 2.2f, h, 20f, h, p); c.drawCircle(x, h, 2.1f, p) } }
            Simge.SIL -> { yol(8f, 6f, 20.5f, 6f, 20.5f, 18f, 8f, 18f, 3f, 12f, kapali = true); c.drawLine(11.5f, 9.8f, 16f, 14.2f, p); c.drawLine(16f, 9.8f, 11.5f, 14.2f, p) }
            Simge.ENTER -> { yol(19f, 6f, 19f, 13f, 5.5f, 13f); yol(9.5f, 9f, 5.5f, 13f, 9.5f, 17f) }
            Simge.HAVA -> { c.save(); c.rotate(28f, 12f, 12f); c.drawRoundRect(8.7f, 6.5f, 15.3f, 19.5f, 2f, 2f, p); c.restore(); c.drawArc(13f, 2f, 21f, 10f, -80f, 100f, false, p); c.drawArc(3f, 14f, 11f, 22f, 100f, 100f, false, p) }
            Simge.KAPAT -> { c.drawLine(6.5f, 6.5f, 17.5f, 17.5f, p); c.drawLine(17.5f, 6.5f, 6.5f, 17.5f, p) }
            Simge.ORTALA -> { c.drawCircle(12f, 12f, 6.5f, p); c.drawPoint(12f, 12f, p); c.drawLine(12f, 2.5f, 12f, 6f, p); c.drawLine(12f, 18f, 12f, 21.5f, p); c.drawLine(2.5f, 12f, 6f, 12f, p); c.drawLine(18f, 12f, 21.5f, 12f, p) }
            Simge.TAMAM -> yol(5f, 12.5f, 10f, 17.5f, 19.5f, 7f)
        }
        c.restore()
    }
}

/** Basılınca küçülüp parlayan tuş. [f] basışta true, bırakışta false alır. */
@SuppressLint("ViewConstructor")
class Tus(c: Context, private val simge: Simge?, private val yazi: String, private val zemin: Int = PANEL, private val yuvarlak: Boolean = true, private val simgeBoy: Int = 26, private val yaziGoster: Boolean = simge == null, private val f: (Boolean) -> Unit) : View(c) {
    var secili = false; set(v) { field = v; invalidate() }
    private var basili = false; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = ORTA }
    init { contentDescription = yazi; isClickable = true; isFocusable = true; defaultFocusHighlightEnabled = false }
    override fun performClick(): Boolean { super.performClick(); f(true); postDelayed({ f(false) }, 60); return true } // ekran okuyucu
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { when (e.actionMasked) { MotionEvent.ACTION_DOWN -> bas(true); MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> bas(false) }; return true }
    private fun bas(b: Boolean) { if (b == basili) return; basili = b; if (b) tikla(); animate().scaleX(if (b) .93f else 1f).scaleY(if (b) .93f else 1f).setDuration(if (b) 50 else 120).start(); invalidate(); f(b) }
    override fun onDetachedFromWindow() { if (basili) { basili = false; f(false) }; super.onDetachedFromWindow() }
    override fun onDraw(k: Canvas) { if (width < 8 || height < 8) return // ekran dönerken boy bir an sıfır olur
       
        val w = width.toFloat(); val h = height.toFloat(); val o = resources.displayMetrics.density; val r = if (yuvarlak) min(w, h) / 2 else 16 * o
        if (zemin != 0 || basili || secili) { val z = if (zemin == 0) 0x00FFFFFF else zemin; p.color = when { secili -> MAVI; basili -> if (zemin == 0) 0x33FFFFFF else karis(z, Color.WHITE, .22f); else -> z }; k.drawRoundRect(0f, 0f, w, h, r, r, p) }
        val cok = simge != null && yaziGoster; val cy = if (cok) h / 2 - 8 * o else h / 2
        if (simge != null) Cizer.ciz(k, simge, w / 2, cy, simgeBoy * o, Color.WHITE)
        if (yaziGoster) { p.textSize = (if (cok) 11 else 15) * o * resources.configuration.fontScale.coerceAtMost(1.15f); p.color = if (cok) 0xFFC9D5EA.toInt() else Color.WHITE
            val en = p.measureText(yazi); if (en > w - 10 * o) p.textSize *= (w - 10 * o) / en
            k.drawText(yazi, w / 2, if (cok) cy + simgeBoy * o / 2 + 13 * o else h / 2 - (p.ascent() + p.descent()) / 2, p) }
    }
}

/** Yön halkası: dört yön ve ortada OK. [hat] kipinde 8 yön verir, OK yoktur. */
@SuppressLint("ViewConstructor")
class Halka(c: Context, private val hat: Boolean = false, private val f: (Int, Boolean) -> Unit) : View(c) {
    private var basili = -1; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val al = RectF()
    init { contentDescription = if (hat) "Yön tuşları" else "Yön tuşları, ortası tamam" }
    private fun bul(x: Float, y: Float): Int { val r = min(width, height) / 2f; val u = x - width / 2f; val v = y - height / 2f; val d = hypot(u, v)
        if (hat) { if (d < r * .18f) return -1; return ((atan2(u, -v) * 4 / PI.toFloat()).roundToInt() + 8) % 8 }
        if (d < r * .43f) return TAMAM; if (d > r * 1.15f) return -1; return ((atan2(u, -v) * 2 / PI.toFloat()).roundToInt() + 4) % 4 }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { when (e.actionMasked) {
        MotionEvent.ACTION_DOWN -> sec(bul(e.x, e.y)); MotionEvent.ACTION_MOVE -> if (hat) sec(bul(e.x, e.y)); MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> sec(-1) }; return true }
    private fun sec(n: Int) { if (n == basili) return; if (basili >= 0) f(basili, false); basili = n; if (n >= 0) { tikla(); f(n, true) }; invalidate() }
    override fun onDetachedFromWindow() { sec(-1); super.onDetachedFromWindow() }
    override fun onDraw(k: Canvas) { if (width < 8 || height < 8) return // ekran dönerken boy bir an sıfır olur
       
        val r = min(width, height) / 2f; val cx = width / 2f; val cy = height / 2f; val o = resources.displayMetrics.density; p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx, cy - r * .5f, r * 1.7f, 0xFF2A3B62.toInt(), 0xFF131C33.toInt(), Shader.TileMode.CLAMP); k.drawCircle(cx, cy, r, p); p.shader = null
        if (basili in 0..7) { val a = basili * (if (hat) 45f else 90f) - 90; val g = if (hat) 45f else 88f; p.shader = RadialGradient(cx, cy, r, intArrayOf(0, 0x331E90FF, 0xB31E90FF.toInt()), floatArrayOf(.3f, .5f, 1f), Shader.TileMode.CLAMP); al.set(cx - r, cy - r, cx + r, cy + r); k.drawArc(al, a - g / 2, g, true, p); p.shader = null }
        p.style = Paint.Style.STROKE; p.strokeWidth = o; p.color = 0x33FFFFFF; k.drawCircle(cx, cy, r - o / 2, p)
        p.strokeWidth = (if (hat) 2.4f else 3.2f) * o; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        for (i in 0..3) { k.save(); k.rotate(i * 90f, cx, cy); val yy = cy - r * .72f; val b = r * .075f; p.color = if (basili == (if (hat) i * 2 else i)) Color.WHITE else 0xFFB9C8E4.toInt()
            k.drawPath(Path().apply { moveTo(cx - b * 1.5f, yy + b * .75f); lineTo(cx, yy - b * .75f); lineTo(cx + b * 1.5f, yy + b * .75f) }, p); k.restore() }
        p.style = Paint.Style.FILL; if (hat) { p.color = 0xFF0D1528.toInt(); k.drawCircle(cx, cy, r * .2f, p); return }
        val d = r * (if (basili == TAMAM) .40f else .43f); p.color = 0xFF0A1122.toInt(); k.drawCircle(cx, cy, r * .47f, p)
        p.shader = LinearGradient(cx - d, cy - d, cx + d, cy + d, if (basili == TAMAM) 0xFF7CC4FF.toInt() else 0xFF3FA2FF.toInt(), 0xFF0E56C2.toInt(), Shader.TileMode.CLAMP); k.drawCircle(cx, cy, d, p); p.shader = null
        p.color = Color.WHITE; p.textAlign = Paint.Align.CENTER; p.typeface = ORTA; p.textSize = r * .2f; k.drawText("OK", cx, cy - (p.ascent() + p.descent()) / 2, p)
    }
    companion object { const val TAMAM = 9 }
}

/** Dokunmatik yüzey: tek parmak imleç, dokunma tık, iki parmak kaydırma, basılı tutma sürükleme. */
@SuppressLint("ViewConstructor")
class Yuzey(c: Context, private val h: Hareket, private val is_: Isler) : View(c) {
    interface Isler { fun tasi(dx: Float, dy: Float); fun teker(n: Int); fun tik(); fun surukle(b: Boolean); fun geri() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var sx = 0f; private var sy = 0f; private var t0 = 0L; private var st = 0L; private var yol = 0f; private var cok = 0; private var ty = 0f; private var tut = false
    private val parmak = ArrayList<PointF>(); private val uzun = Runnable { if (cok == 1 && yol < dp(8)) { tut = true; tikla(true); is_.surukle(true); invalidate() } }
    private val kay = Kaydirma(); private var seritte = false; private var sid = -1; private var ky = 0f; private var kt = 0L
    private val kayma = object : Runnable { override fun run() { val t = SystemClock.uptimeMillis(); adim(kay.kay(t - kt)); kt = t; if (kay.kayiyor) postOnAnimation(this) } }
    init { contentDescription = "Dokunmatik yüzey" }
    private fun adim(n: Int) { if (n == 0) return; if (titresim) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); is_.teker(n) }
    private fun kaymayiDurdur() { kay.dur(); removeCallbacks(kayma) }
    /** İlk parmak şeride değdiyse, tüm parmaklar kalkana dek olaylar buraya gelir. */
    private fun seritDokun(e: MotionEvent) {
        val o = resources.displayMetrics.density
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { sid = e.getPointerId(0); ky = e.y; kt = e.eventTime; kay.basla() }
            MotionEvent.ACTION_POINTER_DOWN -> if (sid < 0) kaymayiDurdur()
            MotionEvent.ACTION_MOVE -> { val i = e.findPointerIndex(sid); if (i >= 0) { val y = e.getY(i); adim(kay.surukle((y - ky) / o, e.eventTime - kt)); ky = y; kt = e.eventTime } }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == sid) { sid = -1
                if (kay.birak(e.eventTime - kt)) { kt = SystemClock.uptimeMillis(); postOnAnimation(kayma) } }
            MotionEvent.ACTION_CANCEL -> { sid = -1; kaymayiDurdur() }
        }
    }
    /** Android'in kenardan geri hareketi şeritle çakışmasın (sistem en çok 200dp tanır). */
    private fun geriHareketiDisla() {
        if (Build.VERSION.SDK_INT < 29) return
        val b = min(height, dp(200))
        systemGestureExclusionRects = if (serit) listOf(Rect(width - dp(52), (height - b) / 2, width, (height + b) / 2)) else emptyList()
    }
    override fun onLayout(degisti: Boolean, l: Int, t: Int, r: Int, b: Int) { super.onLayout(degisti, l, t, r, b); geriHareketiDisla() }
    /** Ayar penceresi kapanınca şerit yeniden çizilir. */
    override fun onWindowFocusChanged(odak: Boolean) { super.onWindowFocusChanged(odak); geriHareketiDisla(); invalidate() }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { kaymayiDurdur(); seritte = serit && e.x >= width - dp(52) }
        if (seritte) { parmak.clear(); seritDokun(e); invalidate(); return true }
        fun ort(y: Boolean): Float { var t = 0f; for (i in 0 until e.pointerCount) t += if (y) e.getY(i) else e.getX(i); return t / e.pointerCount }
        parmak.clear(); if (e.actionMasked != MotionEvent.ACTION_UP && e.actionMasked != MotionEvent.ACTION_CANCEL) for (i in 0 until e.pointerCount) parmak += PointF(e.getX(i), e.getY(i))
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { sx = e.x; sy = e.y; t0 = e.eventTime; st = t0; yol = 0f; cok = 1; ty = 0f; postDelayed(uzun, 380) }
            MotionEvent.ACTION_POINTER_DOWN -> { cok = max(cok, e.pointerCount); removeCallbacks(uzun); sx = ort(false); sy = ort(true) }
            MotionEvent.ACTION_POINTER_UP -> { st = 0 }
            MotionEvent.ACTION_MOVE -> { val x = ort(false); val y = ort(true); val dx = x - sx; val dy = y - sy; val ilk = st == 0L; val dt = max(1L, e.eventTime - st); sx = x; sy = y; st = e.eventTime
                if (!ilk) { yol += hypot(dx, dy); if (yol >= dp(8)) removeCallbacks(uzun)
                    if (e.pointerCount >= 2) { ty += dy; val n = (ty / dp(22)).toInt(); if (n != 0) { ty -= n * dp(22); is_.teker(n) } }
                    else if (cok == 1 && (yol > dp(3) || tut)) { val o = resources.displayMetrics.density; val v = hypot(dx, dy) / o / dt * 1000; is_.tasi(h.dokun(dx, v), h.dokun(dy, v)) } } }
            MotionEvent.ACTION_UP -> { removeCallbacks(uzun); if (tut) { tut = false; is_.surukle(false) } else if (yol < dp(10) && e.eventTime - t0 < 300) { tikla(); if (cok == 1) is_.tik() else is_.geri() } }
            MotionEvent.ACTION_CANCEL -> { removeCallbacks(uzun); if (tut) { tut = false; is_.surukle(false) } }
        }
        invalidate(); return true
    }
    override fun onDetachedFromWindow() { kaymayiDurdur(); sid = -1; removeCallbacks(uzun); if (tut) { tut = false; is_.surukle(false) }; super.onDetachedFromWindow() }
    private fun seritCiz(k: Canvas, o: Float) {
        val w = width.toFloat(); val hh = height.toFloat(); val x0 = w - 52 * o; val cx = w - 26 * o; val basili = sid >= 0
        p.style = Paint.Style.FILL
        if (basili) { p.color = Color.WHITE; p.shader = LinearGradient(x0, 0f, w, 0f, 0x14FF7A1A, 0x73FF7A1A, Shader.TileMode.CLAMP); k.drawRoundRect(x0, 0f, w, hh, 24 * o, 24 * o, p); p.shader = null }
        p.color = 0x33FFFFFF; k.drawRect(x0, 14 * o, x0 + o, hh - 14 * o, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.4f * o; p.strokeCap = Paint.Cap.ROUND; p.color = if (basili) TURUNCU else SOLUK
        val a = 8 * o; val ust = 22 * o; val alt = hh - 22 * o
        k.drawLine(cx - a, ust + a / 2, cx, ust - a / 2, p); k.drawLine(cx, ust - a / 2, cx + a, ust + a / 2, p)
        k.drawLine(cx - a, alt - a / 2, cx, alt + a / 2, p); k.drawLine(cx, alt + a / 2, cx + a, alt - a / 2, p)
        for (i in -1..1) k.drawLine(cx - a, hh / 2 + i * 7 * o, cx + a, hh / 2 + i * 7 * o, p)
        p.style = Paint.Style.FILL
    }
    override fun onDraw(k: Canvas) { if (width < 8 || height < 8) return // ekran dönerken boy bir an sıfır olur

        val w = width.toFloat(); val hh = height.toFloat(); val o = resources.displayMetrics.density; p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, hh, 0xFF1B2747.toInt(), 0xFF111A30.toInt(), Shader.TileMode.CLAMP); k.drawRoundRect(0f, 0f, w, hh, 24 * o, 24 * o, p); p.shader = null
        val alan = if (serit) w - 52 * o else w // şerit dışındaki genişlik
        p.color = 0x1FFFFFFF; val a = 26 * o; var y = a; while (y < hh - 8 * o) { var x = a; while (x < alan - 8 * o) { k.drawCircle(x, y, o, p); x += a }; y += a }
        for (f in parmak) { val r = (if (tut) 62 else 48) * o; p.shader = RadialGradient(f.x, f.y, r, if (tut) 0xB3FF7A1A.toInt() else 0xB31E90FF.toInt(), 0, Shader.TileMode.CLAMP); k.drawCircle(f.x, f.y, r, p); p.shader = null }
        if (parmak.isEmpty()) { p.color = SOLUK; p.textAlign = Paint.Align.CENTER; p.textSize = 13.5f * o
            val yazilar = listOfNotNull("Kaydır: imleci gezdir", "Dokun: tıkla   ·   Basılı tut: sürükle", "İki parmak: sayfayı kaydır", if (serit) "Sağ kenar: sayfayı kaydır" else null)
            val m = hh / 2 - (if (serit) 34 else 22) * o
            for ((i, s) in yazilar.withIndex()) k.drawText(s, alan / 2, m + i * 24 * o, p) }
        if (serit) seritCiz(k, o)
    }
}

/** Analog çubuk, 0..255 (orta 128). Parmağın değdiği yerden başlar. */
@SuppressLint("ViewConstructor")
class Cubuk(c: Context, private val f: (Int, Int) -> Unit) : View(c) {
    private var px = 0f; private var py = 0f; private var bx = 0f; private var by = 0f; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r get() = min(width, height) * .36f
    init { contentDescription = "Analog çubuk" }
    override fun onDraw(k: Canvas) { if (width < 8 || height < 8) return // ekran dönerken boy bir an sıfır olur
        val cx = width / 2f; val cy = height / 2f; val o = resources.displayMetrics.density
        p.style = Paint.Style.FILL; p.shader = RadialGradient(cx, cy, r * 1.25f, 0xFF0E1730.toInt(), 0xFF24345A.toInt(), Shader.TileMode.CLAMP); k.drawCircle(cx, cy, r * 1.25f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = o; p.color = 0x40FFFFFF; k.drawCircle(cx, cy, r * 1.25f, p); p.style = Paint.Style.FILL
        val x = cx + px * r; val y = cy + py * r; p.shader = LinearGradient(x, y - r * .5f, x, y + r * .5f, 0xFF4FAEFF.toInt(), 0xFF0E56C2.toInt(), Shader.TileMode.CLAMP); k.drawCircle(x, y, r * .52f, p); p.shader = null; p.color = 0x33FFFFFF; k.drawCircle(x, y, r * .3f, p) }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { bx = e.x; by = e.y; tikla() }; MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { px = 0f; py = 0f }
            else -> { px = (e.x - bx) / r; py = (e.y - by) / r; val u = hypot(px, py); if (u > 1) { px /= u; py /= u } } }
        f((128 + px * 127).roundToInt(), (128 + py * 127).roundToInt()); invalidate(); return true
    }
}

/** Gaz ya da fren: parmak yukarı çıktıkça daha çok basılır. */
@SuppressLint("ViewConstructor")
class Pedal(c: Context, private val ad: String, private val renk: Int, private val f: (Int) -> Unit) : View(c) {
    private var d = 0f; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val kes = Path()
    init { contentDescription = ad }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { val y = if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) 0f else (1.15f - e.y / height * .95f).coerceIn(.25f, 1f)
        if (e.actionMasked == MotionEvent.ACTION_DOWN) tikla(); if (abs(y - d) > .015f || y == 0f) { d = y; f((y * 255).roundToInt()); invalidate() }; return true }
    override fun onDetachedFromWindow() { if (d > 0) { d = 0f; f(0) }; super.onDetachedFromWindow() }
    override fun onDraw(k: Canvas) { if (width < 8 || height < 8) return // ekran dönerken boy bir an sıfır olur
        val w = width.toFloat(); val h = height.toFloat(); val o = resources.displayMetrics.density; val r = 22 * o; kes.reset(); kes.addRoundRect(0f, 0f, w, h, r, r, Path.Direction.CW); k.save(); k.clipPath(kes)
        p.style = Paint.Style.FILL; p.color = PANEL; k.drawRect(0f, 0f, w, h, p); p.shader = LinearGradient(0f, h, 0f, 0f, karis(renk, Color.BLACK, .45f), renk, Shader.TileMode.CLAMP); k.drawRect(0f, h * (1 - d), w, h, p); p.shader = null
        p.color = 0x24FFFFFF; var y = 34 * o; while (y < h - 40 * o) { k.drawRoundRect(w * .22f, y, w * .78f, y + 5 * o, 3 * o, 3 * o, p); y += 17 * o }; k.restore()
        p.color = Color.WHITE; p.typeface = ORTA; p.textAlign = Paint.Align.CENTER; p.textSize = 14 * o; k.drawText(ad, w / 2, h - 15 * o, p) }
}

/** Telefonun eğimini gösteren direksiyon. */
class Direksiyon(c: Context) : View(c) {
    var deger = 128; set(v) { if (field != v) { field = v; invalidate() } }
    var aci = 45; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    init { contentDescription = "Direksiyon" }
    override fun onDraw(k: Canvas) { if (width < 8 || height < 8) return // ekran dönerken boy bir an sıfır olur
        val cx = width / 2f; val cy = height / 2f; val r = min(width, height) * .40f; val o = resources.displayMetrics.density; val t = (deger - 128) / 127f
        p.style = Paint.Style.STROKE; p.strokeWidth = 4 * o; p.color = 0x26FFFFFF; val b = r + 11 * o; k.drawArc(cx - b, cy - b, cx + b, cy + b, 210f, 120f, false, p); p.color = TURUNCU; if (abs(t) > .02f) k.drawArc(cx - b, cy - b, cx + b, cy + b, 270f, t * 60, false, p)
        k.save(); k.rotate(t * aci, cx, cy); p.strokeWidth = r * .17f; p.color = 0xFF2C3E68.toInt(); k.drawCircle(cx, cy, r, p); p.strokeWidth = r * .15f
        for (a in listOf(0f, 90f, 180f)) { k.save(); k.rotate(a, cx, cy); k.drawLine(cx + r * .2f, cy, cx + r * .9f, cy, p); k.restore() }
        p.color = TURUNCU; p.strokeWidth = r * .17f; k.drawArc(cx - r, cy - r, cx + r, cy + r, 262f, 16f, false, p); p.style = Paint.Style.FILL; p.color = MAVI; k.drawCircle(cx, cy, r * .26f, p); k.restore() }
}
