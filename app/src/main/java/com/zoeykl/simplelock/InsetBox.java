package com.zoeykl.simplelock;

import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.WindowInsets;

final class InsetBox {
    static Rect safe(WindowInsets i) {
        Rect r=new Rect();
        if (i==null) return r;
        if (Build.VERSION.SDK_INT>=30) {
            Insets edges=i.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            r.set(edges.left,edges.top,edges.right,edges.bottom);
        } else {
            r.set(i.getStableInsetLeft(),i.getStableInsetTop(),i.getStableInsetRight(),i.getStableInsetBottom());
        }
        DisplayCutout cut=i.getDisplayCutout();
        if (cut!=null) r.set(Math.max(r.left,cut.getSafeInsetLeft()),Math.max(r.top,cut.getSafeInsetTop()),
            Math.max(r.right,cut.getSafeInsetRight()),Math.max(r.bottom,cut.getSafeInsetBottom()));
        return r;
    }

    static int visibleBottom(WindowInsets i) {
        int bottom=Build.VERSION.SDK_INT>=30
            ?i.getInsets(WindowInsets.Type.navigationBars()).bottom:i.getSystemWindowInsetBottom();
        DisplayCutout cutout=i.getDisplayCutout();
        if (cutout!=null) bottom=Math.max(bottom,cutout.getSafeInsetBottom());
        return bottom;
    }

    private InsetBox() {}
}
