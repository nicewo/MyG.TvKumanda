package com.myg.tvkumanda

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface

/** Wake-on-LAN: uyuyan TV'yi sihirli paketle uyandırır. */
object Uyandir {
    private val MAC = Regex("[0-9A-Fa-f]{2}([:-][0-9A-Fa-f]{2}){5}")

    fun macCoz(metin: String): ByteArray? {
        val m = metin.trim()
        if (!MAC.matches(m)) return null
        val b = m.split(':', '-').map { it.toInt(16).toByte() }.toByteArray()
        return b.takeUnless { x -> x.all { it == 0.toByte() } || x.all { it == 0xFF.toByte() } }
    }

    /** `ip addr` çıktısında bu IP'yi taşıyan arayüzün MAC adresi. */
    fun arayuzMac(cikti: String, ip: String): String? =
        cikti.split(Regex("(?m)^(?=\\d+: )")).firstOrNull { "inet $ip/" in it }
            ?.let { Regex("link/ether (\\S+)").find(it)?.groupValues?.get(1) }

    fun paket(mac: ByteArray) = ByteArray(102) { if (it < 6) 0xFF.toByte() else mac[(it - 6) % 6] }

    fun gonder(mac: ByteArray, ip: String) {
        val veri = paket(mac)
        val hedefler = mutableSetOf(InetAddress.getByName("255.255.255.255"))
        // Telefonun Wi-Fi (veya TV ile aynı) alt ağının yayın adresi
        runCatching {
            val tv = InetAddress.getByName(ip).address
            for (n in NetworkInterface.getNetworkInterfaces()) {
                if (!n.isUp || n.isLoopback) continue
                for (a in n.interfaceAddresses) {
                    val yayin = a.broadcast ?: continue
                    if (n.name.startsWith("wlan") || ayniAg(a.address.address, tv, a.networkPrefixLength.toInt())) hedefler += yayin
                }
            }
        }
        runCatching {
            DatagramSocket().use { s ->
                s.broadcast = true
                for (h in hedefler) for (port in intArrayOf(9, 7)) runCatching { s.send(DatagramPacket(veri, veri.size, h, port)) }
            }
        }
    }

    private fun ayniAg(a: ByteArray, b: ByteArray, onEk: Int) =
        a.size == b.size && (0 until onEk).all { (a[it / 8].toInt() xor b[it / 8].toInt()) and (0x80 shr (it % 8)) == 0 }
}
