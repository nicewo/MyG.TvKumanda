package com.myg.tvkumanda

import org.junit.Assert.*
import org.junit.Test

class UyandirTest {
    private val mac = byteArrayOf(0x00, 0x1A, 0x2B, 0x3C, 0x4D, 0xFE.toByte())

    @Test fun macCoz() {
        assertArrayEquals(mac, Uyandir.macCoz("00:1a:2b:3c:4d:fe\n"))
        assertArrayEquals(mac, Uyandir.macCoz("00-1A-2B-3C-4D-FE"))
    }
    @Test fun gecersizMac() {
        for (m in listOf("", "00:1a:2b:3c:4d", "00:1a:2b:3c:4d:fg", "cat: Permission denied", "00:00:00:00:00:00", "ff:ff:ff:ff:ff:ff")) assertNull(m, Uyandir.macCoz(m))
    }
    @Test fun paket() {
        val p = Uyandir.paket(mac)
        assertEquals(102, p.size)
        assertTrue(p.take(6).all { it == 0xFF.toByte() })
        for (i in 0 until 16) assertArrayEquals(mac, p.copyOfRange(6 + i * 6, 12 + i * 6))
    }
    @Test fun arayuzMac() {
        val c = "1: lo: <LOOPBACK>\n    link/loopback 00:00:00:00:00:00\n    inet 127.0.0.1/8 scope host lo\n" +
            "2: eth0: <UP>\n    link/ether 00:1a:2b:3c:4d:fe brd ff:ff:ff:ff:ff:ff\n    inet 192.168.1.5/24 brd 192.168.1.255\n" +
            "3: wlan0: <UP>\n    link/ether 11:22:33:44:55:66 brd ff:ff:ff:ff:ff:ff\n    inet 192.168.1.50/24\n"
        assertEquals("00:1a:2b:3c:4d:fe", Uyandir.arayuzMac(c, "192.168.1.5"))
        assertNull(Uyandir.arayuzMac(c, "192.168.1.9"))
    }
}
