package com.zoeykl.simplelock;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public final class WakeAccessibility extends AccessibilityService {
    private final Runnable check=WatchService::checkPower;
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        // Window transitions are only a hint. Read the display state and never inspect window content.
        WatchService.checkPower();
    }
    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (event.getAction()==KeyEvent.ACTION_UP && (event.getKeyCode()==KeyEvent.KEYCODE_POWER
            || event.getKeyCode()==KeyEvent.KEYCODE_SLEEP || event.getKeyCode()==KeyEvent.KEYCODE_WAKEUP)) {
            Jobs.main.removeCallbacks(check);
            Jobs.main.postDelayed(check,150);
        }
        return false;
    }
    @Override public void onInterrupt() { Jobs.main.removeCallbacks(check); }
    @Override public void onDestroy() { onInterrupt(); super.onDestroy(); }
}
