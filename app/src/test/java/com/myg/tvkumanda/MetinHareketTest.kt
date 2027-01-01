package com.myg.tvkumanda

import org.junit.Assert.*
import org.junit.Test

class MetinHareketTest {
    @Test fun fark() {
        assertEquals("a", Metin.fark("", "a")); assertEquals("ş", Metin.fark("ku", "kuş")); assertEquals("\b\bediye", Metin.fark("hepy", "hepy".dropLast(2) + "ediye"))
        assertEquals("\b", Metin.fark("a😀", "a")); assertEquals("\b😁", Metin.fark("a😀", "a😁")); assertEquals("", Metin.fark("x", "x"))
    }
    @Test fun parcala() {
        val s = "şığüö😀".repeat(100); val p = Metin.parcala(s); assertEquals(s, p.joinToString("") { String(it) }); assertTrue(p.all { it.size <= 240 && '\uFFFD' !in String(it) })
        assertTrue(Metin.parcala("ş".repeat(5000)).sumOf { it.size } <= 4000); assertTrue(Metin.parcala("").isEmpty())
    }
    @Test fun tuslar() {
        assertEquals(0x04 to false, Metin.tus('a')); assertEquals(0x04 to true, Metin.tus('A')); assertEquals(0x16 to false, Metin.tus('ş')); assertEquals(0x0C to true, Metin.tus('İ'))
        assertEquals(0x27 to false, Metin.tus('0')); assertEquals(0x1F to true, Metin.tus('@')); assertEquals(0x38 to true, Metin.tus('?')); assertNull(Metin.tus('€'))
    }
    @Test fun adres() {
        assertEquals("https://a.com/x?y=1", Metin.adres("Şuna bak: https://a.com/x?y=1.")); assertNull(Metin.adres("intent://x")); assertNull(Metin.adres(null)); assertNull(Metin.adres("javascript:alert(1)"))
    }
    @Test fun hareket() {
        val h = Hareket(); h.hiz = 999; assertEquals(250, h.hiz); h.hiz = 1; assertEquals(30, h.hiz); h.hiz = 100; h.aci = 5; assertEquals(20, h.aci); h.aci = 45
        assertEquals(0f to 0f, h.hava(0.01f, -0.01f, .01f).let { it.first + 0f to it.second + 0f }); assertTrue(h.hava(-2f, 0f, .01f).first > 15)
        assertEquals(128, h.direksiyon(0f, 9.8f)); assertEquals(255, h.direksiyon(9.8f, 9.8f)); assertEquals(0, h.direksiyon(-9.8f, 9.8f))
        h.direksiyon(2f, 9.8f); h.ortala(); assertEquals(128, h.direksiyon(2f, 9.8f))
    }
}
