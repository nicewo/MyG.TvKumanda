package com.myg.tvkumanda

import org.junit.Assert.*
import org.junit.Test

class AdresTest {
    @Test fun yerel() {
        for (a in listOf("10.0.0.5", "172.16.0.1", "172.31.255.254", "192.168.1.20")) assertEquals(a, TvBaglanti.yerelAdres(a))
        assertEquals("192.168.1.20", TvBaglanti.yerelAdres(" 192.168.1.20\n"))
    }
    @Test fun gecersizVeyaDisAg() {
        for (a in listOf("", "192.168.1", "192.168.1.20.1", "192.168.1.256", "192.168.01.20", "192.168.1.20:5555", "tv.local", "::1",
            "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.1.1", "127.0.0.1", "169.254.1.1", "0.0.0.0")) assertNull(a, TvBaglanti.yerelAdres(a))
    }
}
