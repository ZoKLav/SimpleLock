package com.zoeykl.simplelock;

import android.app.Activity;
import android.os.Bundle;

public final class PreviewActivity extends Activity {
    private LockFace face;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); Windows.fullscreen(this,false);
        if (Store.locked(this)) { finish(); return; }
        face=new LockFace(this,true,getIntent().getBooleanExtra("pin",false),reset->finish());
        setContentView(face);
    }
    @Override protected void onResume() {
        super.onResume();
        if (Store.locked(this)) { finish(); return; }
        Windows.fullscreen(this,false);
    }
}
