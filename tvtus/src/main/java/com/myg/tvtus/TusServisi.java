package com.myg.tvtus;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/** Kumandanın EXIT tuşu (KEYCODE_TV) canlı TV yerine ana ekrana döner. Diğer tuşlara dokunmaz, kayıt tutmaz. */
public class TusServisi extends AccessibilityService {
    @Override protected boolean onKeyEvent(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_TV) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            android.util.Log.i("MYGTUS", "EXIT -> ana ekran");
            performGlobalAction(GLOBAL_ACTION_HOME);
        }
        return true;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
}
