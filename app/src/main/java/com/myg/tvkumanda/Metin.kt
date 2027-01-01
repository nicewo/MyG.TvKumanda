package com.myg.tvkumanda

/** Telefonda yazılanı TV'ye taşıyan hesaplar. Silme \b, tümünü silme \u0001, Enter \n ile gösterilir. */
object Metin {
    const val SIL = '\b'; const val TEMIZLE = '\u0001'; const val ENTER = '\n'
    const val PARCA = 240; const val EN_COK = 4000

    /** TV'deki imleç sondadır: ortak baş korunur, gerisi silinip yeniden yazılır. */
    fun fark(eski: String, yeni: String): String {
        var n = 0; while (n < eski.length && n < yeni.length && eski[n] == yeni[n]) n++
        if (n > 0 && eski[n - 1].isHighSurrogate()) n-- // emoji ortadan bölünmesin
        return SIL.toString().repeat(eski.codePointCount(n, eski.length)) + yeni.substring(n)
    }
    /** UTF-8 parçalar; hiçbir karakter ortadan bölünmez, toplam sınırı aşan kısım atılır. */
    fun parcala(s: String): List<ByteArray> {
        val l = ArrayList<ByteArray>(); val b = java.io.ByteArrayOutputStream(); var top = 0; var i = 0
        while (i < s.length) {
            val c = s.codePointAt(i); i += Character.charCount(c); val u = String(Character.toChars(c)).toByteArray()
            if (top + u.size > EN_COK) break
            if (b.size() + u.size > PARCA) { l += b.toByteArray(); b.reset() }
            b.write(u); top += u.size
        }
        if (b.size() > 0) l += b.toByteArray()
        return l
    }

    private const val TR = "çğıöşüÇĞİÖŞÜâîûÂÎÛ"; private const val AS = "cgiosuCGIOSUaiuAIU"
    private const val SHIFTLI = "!@#$%^&*()_+{}|:\"~<>?"; private const val DUZ = "1234567890-=[]\\;'`,./"
    private val isaret = mapOf('-' to 0x2D, '=' to 0x2E, '[' to 0x2F, ']' to 0x30, '\\' to 0x31, ';' to 0x33, '\'' to 0x34, '`' to 0x35, ',' to 0x36, '.' to 0x37, '/' to 0x38, ' ' to 0x2C, '\n' to 0x28, '\b' to 0x2A)
    /** Bluetooth yedeği: harf → (kod, shift). Türkçe harf en yakın İngilizce harfe iner, bilinmeyen atlanır. */
    fun tus(h: Char): Pair<Int, Boolean>? {
        val c = TR.indexOf(h).let { if (it >= 0) AS[it] else h }; val s = SHIFTLI.indexOf(c); val d = if (s >= 0) DUZ[s] else c
        val kod = when (d) { in 'a'..'z' -> 4 + (d - 'a'); in 'A'..'Z' -> 4 + (d - 'A'); in '1'..'9' -> 0x1E + (d - '1'); '0' -> 0x27; else -> isaret[d] ?: return null }
        return kod to (s >= 0 || d in 'A'..'Z')
    }

    private val adresDeseni = Regex("https?://[^\\s<>\"]+", RegexOption.IGNORE_CASE)
    fun adres(s: String?): String? = s?.let { adresDeseni.find(it)?.value?.trimEnd('.', ',', ')', ';') }?.takeIf { it.length <= 2000 }
}
