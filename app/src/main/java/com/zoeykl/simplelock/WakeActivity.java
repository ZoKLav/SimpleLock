package com.zoeykl.simplelock;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class WakeActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private LockFace face;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); Windows.fullscreen(this,true);
        if (!Store.locked(this) || WatchService.showing()) { finishAndRemoveTask(); return; }
        Store.of(this).registerOnSharedPreferenceChangeListener(this);
        makeFace(false);
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        if (face!=null && Store.locked(this)) makeFace(face.pinVisible());
    }
    private void makeFace(boolean pin) {
        face=new LockFace(this,false,pin,reset->{
            if (WatchService.release(this,reset)) finishAndRemoveTask(); else face.fresh();
        });
        setContentView(face);
    }
    @Override protected void onResume() {
        super.onResume();
        if (!Store.locked(this) || WatchService.showing()) { finishAndRemoveTask(); return; }
        Windows.fullscreen(this,true); if (face!=null) face.awake(true);
        WatchService.activityVisible(true);
    }
    @Override protected void onPause() { WatchService.activityVisible(false); if (face!=null) face.awake(false); super.onPause(); }
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key) {
        if (!Store.locked(this) || WatchService.showing()) finishAndRemoveTask();
    }
    @Override public void onBackPressed() {}
    @Override protected void onDestroy() {
        Store.of(this).unregisterOnSharedPreferenceChangeListener(this); super.onDestroy();
    }
}
