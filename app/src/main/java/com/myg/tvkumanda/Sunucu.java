package com.myg.tvkumanda;

import android.content.ClipData;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import java.io.*;
import java.lang.reflect.Method;
import java.net.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TV'de adb shell yetkisiyle çalışır (app_process). /dev/uhid ile sanal klavye+fare+kol açar,
 * telefondan gelen HID raporlarını aynen işler; yazı, uygulama ve adres komutlarını uygular.
 * Argümanlar: port, anahtar (hex), HID tanımı (hex). Çerçeve: [uzunluk][rapor no ya da komut + veri]
 * Komut: F0 metin parçası, F1 metin bitti, F2 uygulama (paket/ekran), F3 adres parçası, F4 adres bitti.
 * TV → telefon tek bayt: 0x10 TV klavyesi kapandı, 0x11 açıldı.
 */
public class Sunucu {
    static byte[] hex(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }

    public static void main(String[] a) throws Exception {
        byte[] anahtar = hex(a[1]), tanim = hex(a[2]);
        if (anahtar.length < 16) throw new IllegalArgumentException("anahtar kisa");
        try (ServerSocket ss = new ServerSocket()) {
            ss.setReuseAddress(true); ss.bind(new InetSocketAddress(Integer.parseInt(a[0])));
            System.out.println("HAZIR " + ss.getLocalPort() + ";"); // port 0 istenir: her telefon kendi boş portunu alır
            System.out.flush();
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
        ExecutorService isci = Executors.newSingleThreadExecutor(); // yazı yazarken fare takılmasın
        ByteArrayOutputStream metin = new ByteArrayOutputStream(), adres = new ByteArrayOutputStream();
        // Telefon saniyede bir yaşam çerçevesi (uzunluk 0) yollar; kesilirse aygıt kapanır, tuş basılı kalmaz
        try (RandomAccessFile u = new RandomAccessFile("/dev/uhid", "rw")) {
            ByteBuffer c = ByteBuffer.allocate(4 + 128 + 64 + 64 + 2 + 2 + 16 + 4096).order(ByteOrder.LITTLE_ENDIAN);
            c.putInt(11); c.put("MyG TV Kumanda".getBytes(StandardCharsets.UTF_8));
            c.position(4 + 256); c.putShort((short) tanim.length).putShort((short) 6).putInt(0x4D59).putInt(0x4701).putInt(1).putInt(0).put(tanim);
            u.write(c.array());
            s.getOutputStream().write(1);
            System.out.println("bagli"); System.out.flush();
            klavyeyiIzle(s);
            while (true) {
                int n = in.readUnsignedByte(); if (n == 0) continue;
                ByteBuffer r = ByteBuffer.allocate(6 + n).order(ByteOrder.LITTLE_ENDIAN); r.putInt(12).putShort((short) n);
                byte[] d = r.array(); in.readFully(d, 6, n);
                int tur = d[6] & 0xFF;
                if (tur < 0xF0) { u.write(d); continue; }
                switch (tur) {
                    case 0xF0: if (metin.size() < 4000) metin.write(d, 7, n - 1); break;
                    case 0xF1: { final String m = new String(metin.toByteArray(), StandardCharsets.UTF_8); metin.reset(); isci.execute(() -> dene(() -> yaz(m))); break; }
                    case 0xF2: { final String p = new String(d, 7, n - 1, StandardCharsets.US_ASCII); if (p.matches("[A-Za-z0-9_.]{3,120}/[A-Za-z0-9_.$]{1,120}")) isci.execute(() -> dene(() -> calistir("am", "start", "-n", p))); break; }
                    case 0xF3: if (adres.size() < 2000) adres.write(d, 7, n - 1); break;
                    case 0xF4: { final String a = new String(adres.toByteArray(), StandardCharsets.UTF_8); adres.reset(); if (a.matches("(?i)https?://\\S{3,2000}")) isci.execute(() -> dene(() -> ac(a))); break; }
                }
            }
        }
    }

    interface Is { void yap() throws Exception; }
    /** Bir komutun hatası oturumu düşürmez; yazılan metin günlüğe girmez. */
    static void dene(Is i) { try { i.yap(); } catch (Throwable t) { System.out.println("komut olmadi: " + t.getClass().getSimpleName()); System.out.flush(); } }

    /** Kabuk kullanılmaz, parametreler ayrı ayrı verilir. */
    static String calistir(String... k) throws Exception {
        Process p = new ProcessBuilder(k).redirectErrorStream(true).start(); p.getOutputStream().close();
        StringBuilder b = new StringBuilder(); try (Reader r = new InputStreamReader(p.getInputStream())) { char[] t = new char[2048]; int n; while ((n = r.read(t)) > 0) if (b.length() < 8000) b.append(t, 0, n); }
        p.waitFor(); return b.toString();
    }
    static void ac(String a) throws Exception {
        if (calistir("am", "start", "-a", "android.intent.action.VIEW", "-n", "com.mygtech.orbit/.MainActivity", "-d", a).contains("Error")) calistir("am", "start", "-a", "android.intent.action.VIEW", "-d", a);
    }

    // --- yazı: İngilizce harfler tuş olarak, diğerleri pano + yapıştır ile gider ---
    static void yaz(String m) throws Exception {
        StringBuilder duz = new StringBuilder(), ozel = new StringBuilder();
        for (int i = 0; i < m.length(); i++) {
            char h = m.charAt(i);
            if (h == '\b' || h == '\n' || h == 1) {
                bosalt(duz, ozel);
                if (h == '\b') tus(KeyEvent.KEYCODE_DEL, 0); else if (h == '\n') tus(KeyEvent.KEYCODE_ENTER, 0);
                else { tus(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON); tus(KeyEvent.KEYCODE_DEL, 0); }
            } else if (h >= ' ' && h < 127) { if (ozel.length() > 0) bosalt(duz, ozel); duz.append(h); }
            else { if (duz.length() > 0) bosalt(duz, ozel); ozel.append(h); }
        }
        bosalt(duz, ozel);
    }
    static void bosalt(StringBuilder duz, StringBuilder ozel) throws Exception {
        if (duz.length() > 0) {
            KeyEvent[] e = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(duz.toString().toCharArray());
            if (e != null) for (KeyEvent t : e) isle(KeyEvent.changeTimeRepeat(t, SystemClock.uptimeMillis(), 0)); else yapistir(duz.toString());
            duz.setLength(0);
        }
        if (ozel.length() > 0) { yapistir(ozel.toString()); ozel.setLength(0); }
    }
    static void tus(int kod, int meta) throws Exception {
        long t = SystemClock.uptimeMillis();
        for (int e = 0; e < 2; e++) isle(new KeyEvent(t, SystemClock.uptimeMillis(), e, kod, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD));
    }
    private static Object girdi; private static Method girdiIsle;
    /** Uygulama tuşu işleyene kadar beklenir; harflerin sırası karışmaz. */
    static void isle(InputEvent e) throws Exception {
        if (girdi == null) {
            Class<?> c; try { c = Class.forName("android.hardware.input.InputManagerGlobal"); } catch (ClassNotFoundException x) { c = Class.forName("android.hardware.input.InputManager"); }
            girdiIsle = c.getMethod("injectInputEvent", InputEvent.class, int.class); girdi = c.getMethod("getInstance").invoke(null);
        }
        // Basış beklenmez: yavaş uygulamada bırakış gecikirse TV harfi tekrarlar
        girdiIsle.invoke(girdi, e, ((KeyEvent) e).getAction() == KeyEvent.ACTION_DOWN ? 0 : 2);
    }
    static Object servis(String ad, String arayuz) throws Exception { return Class.forName(arayuz + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, bag(ad)); }
    static IBinder bag(String ad) throws Exception { return (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, ad); }
    static void yapistir(String s) throws Exception {
        ClipData veri = ClipData.newPlainText("MyG", s); PersistableBundle ek = new PersistableBundle();
        ek.putBoolean("com.android.systemui.SUPPRESS_CLIPBOARD_OVERLAY", true); ek.putBoolean("android.content.extra.IS_SENSITIVE", true); veri.getDescription().setExtras(ek);
        Object pano = servis("clipboard", "android.content.IClipboard"); Method m = null;
        for (Method x : pano.getClass().getMethods()) if (x.getName().equals("setPrimaryClip")) m = x;
        // Parametreler Android sürümüne göre artar: (ClipData, paket, etiket, kullanıcı, aygıt)
        Class<?>[] t = m.getParameterTypes(); Object[] p = new Object[t.length]; boolean paket = false;
        for (int i = 0; i < t.length; i++) { if (t[i] == ClipData.class) p[i] = veri; else if (t[i] == String.class && !paket) { p[i] = "com.android.shell"; paket = true; } else if (t[i] == int.class) p[i] = 0; }
        m.invoke(pano, p);
        Thread.sleep(40); tus(KeyEvent.KEYCODE_PASTE, 0); Thread.sleep(60); // uygulama panoyu okumadan değişmesin
    }

    /** TV'de yazı alanı açılınca telefona haber verir. */
    static void klavyeyiIzle(Socket s) {
        Thread t = new Thread(() -> { try {
            IBinder ime = bag("input_method"); boolean son = false;
            while (!s.isClosed()) {
                Thread.sleep(900); ParcelFileDescriptor[] b = ParcelFileDescriptor.createPipe(); boolean acik = false;
                ime.dumpAsync(b[1].getFileDescriptor(), new String[0]); b[1].close();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(new ParcelFileDescriptor.AutoCloseInputStream(b[0])))) { String l; while ((l = r.readLine()) != null) if (l.contains("mInputShown=true")) acik = true; }
                if (acik != son) { son = acik; s.getOutputStream().write(acik ? 0x11 : 0x10); }
            }
        } catch (Throwable e) { System.out.println("klavye izlenemedi: " + e.getClass().getSimpleName()); } });
        t.setDaemon(true); t.start();
    }
}
