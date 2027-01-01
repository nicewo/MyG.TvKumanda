package com.myg.tvbagla;

import android.app.Activity;
import android.app.Instrumentation;
import android.bluetooth.*;
import android.os.Bundle;
import java.util.concurrent.*;

/** TV'nin, eşleşmiş telefonu HID giriş aygıtı olarak eklemesini başlatır (adb: am instrument). */
public class Bagla extends Instrumentation {
    private String mac;
    @Override public void onCreate(Bundle b) { mac = b.getString("mac"); start(); }
    @Override public void onStart() {
        Bundle r = new Bundle(); StringBuilder s = new StringBuilder();
        try {
            getUiAutomation().adoptShellPermissionIdentity();
            BluetoothAdapter a = getTargetContext().getSystemService(BluetoothManager.class).getAdapter();
            BluetoothDevice d = a.getRemoteDevice(mac);
            s.append("bond=").append(d.getBondState()).append(" uuids=").append(java.util.Arrays.toString(d.getUuids())).append('\n');
            CompletableFuture<BluetoothProfile> f = new CompletableFuture<>();
            a.getProfileProxy(getTargetContext(), new BluetoothProfile.ServiceListener() {
                public void onServiceConnected(int p, BluetoothProfile x) { f.complete(x); }
                public void onServiceDisconnected(int p) {}
            }, 4 /* HID_HOST */);
            BluetoothProfile h = f.get(8, TimeUnit.SECONDS);
            s.append("connect=").append(h.getClass().getMethod("connect", BluetoothDevice.class).invoke(h, d)).append('\n');
            for (int i = 0; i < 10; i++) { Thread.sleep(1000); s.append(h.getConnectionState(d)).append(' '); }
        } catch (Throwable t) { s.append(android.util.Log.getStackTraceString(t)); }
        r.putString("sonuc", s.toString()); finish(Activity.RESULT_OK, r);
    }
}
