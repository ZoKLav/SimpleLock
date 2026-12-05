package com.zoeykl.simplelock;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class Jobs {
    static final Handler main=new Handler(Looper.getMainLooper());
    static final ExecutorService data=Executors.newFixedThreadPool(3);
    static final ExecutorService pins=Executors.newSingleThreadExecutor();
    static final ExecutorService shell=Executors.newSingleThreadExecutor();
    private Jobs() {}
}
