package com.myg.tvkumanda

import org.junit.Assert.*
import org.junit.Test

class GuncelleyiciTest {
    @Test fun etiket() { assertEquals(42, surumCoz("build-42")); assertNull(surumCoz("v1.0")); assertNull(surumCoz("build-4x")) }
    @Test fun yerelDerlemeGuncellenmez() { assertFalse(guncellemeVarMi(9, 1)); assertTrue(guncellemeVarMi(9, 8)); assertFalse(guncellemeVarMi(8, 8)) }
    @Test fun yalnizGithub() {
        assertTrue(adresUygun("https://github.com/a/b.apk")); assertTrue(adresUygun("https://release-assets.githubusercontent.com/x"))
        listOf("http://github.com/a", "https://github.com.kotu.com/a", "https://x@github.com/a", "https://github.com:8443/a", "https://kotugithubusercontent.com/a").forEach { assertFalse(it, adresUygun(it)) }
    }
}
