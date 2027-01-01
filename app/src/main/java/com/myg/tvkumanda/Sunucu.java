package com.myg.tvkumanda;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * TV'de adb shell yetkisiyle çalışır (app_process). /dev/uhid ile sanal klavye+fare+kol açar,
 * telefondan gelen HID raporlarını aynen işler.
 * Argümanlar: port, anahtar (hex), HID tanımı (hex). Çerçeve: [uzunluk][rapor no + veri]
 */
public class Sunucu {
    static byte[] hex(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }

    public static void main(String[] a) throws Exception {
        byte[] anahtar = hex(a[1]), tanim = hex(a[2]);
        if (anahtar.length < 16) throw new IllegalArgumentException("anahtar kisa");
        try (ServerSocket ss = new ServerSocket()) {
            ss.setReuseAddress(true); ss.bind(new InetSocketAddress(Integer.parseInt(a[0])));
            System.out.println("HAZIR " + ss.getLocalPort() + ";"); // port 0 istenir: her telefon kendi boş portunu alır System.out.flush();
            // Tek oturum: telefon kopunca alıcı da kapanır, açık port kalmaz
            ss.setSoTimeout(15000);
            try (Socket s = ss.accept()) { hizmet(s, anahtar, tanim); }
            catch (IOException e) { System.out.println("koptu: " + e); }
        }
        System.exit(0);
    }

    static void hizmet(Socket s, byte[] anahtar, byte[] tanim) throws IOException {
        s.setTcpNoDelay(true); s.setSoTimeout(5000);
        DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        byte[] k = new byte[anahtar.length]; in.readFully(k);
        if (!MessageDigest.isEqual(k, anahtar)) { System.out.println("yanlis anahtar"); return; }
        // Telefon saniyede bir yaşam çerçevesi (uzunluk 0) yollar; kesilirse aygıt kapanır, tuş basılı kalmaz
        try (RandomAccessFile u = new RandomAccessFile("/dev/uhid", "rw")) {
            ByteBuffer c = ByteBuffer.allocate(4 + 128 + 64 + 64 + 2 + 2 + 16 + 4096).order(ByteOrder.LITTLE_ENDIAN);
            c.putInt(11); c.put("MyG TV Kumanda".getBytes(StandardCharsets.UTF_8));
            c.position(4 + 256); c.putShort((short) tanim.length).putShort((short) 6).putInt(0x4D59).putInt(0x4701).putInt(1).putInt(0).put(tanim);
            u.write(c.array());
            s.getOutputStream().write(1);
            System.out.println("bagli"); System.out.flush();
            while (true) {
                int n = in.readUnsignedByte(); if (n == 0) continue;
                ByteBuffer r = ByteBuffer.allocate(6 + n).order(ByteOrder.LITTLE_ENDIAN); r.putInt(12).putShort((short) n);
                in.readFully(r.array(), 6, n); u.write(r.array());
            }
        }
    }
}
