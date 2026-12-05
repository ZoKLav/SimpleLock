package com.zoeykl.simplelock;

import android.content.Context;
import android.os.SystemClock;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.*;

final class BarGuard {
    private static final ScheduledExecutorService BAR_IO=Executors.newSingleThreadScheduledExecutor();
    private static final ScheduledExecutorService USB_IO=Executors.newSingleThreadScheduledExecutor();
    private final ScheduledExecutorService io;
    private final String command;
    private final boolean usb;
    private final java.io.File journal;
    private ScheduledFuture<?> task;
    private volatile boolean enabled;
    private java.lang.Process child;
    private OutputStream heartbeat;
    private long lastStart=-15000;

    BarGuard(Context context,boolean usb) {
        this.usb=usb;
        io=usb?USB_IO:BAR_IO;
        String apk=quote(context.getApplicationInfo().sourceDir);
        int user=android.os.Process.myUid()/100000;
        journal=usb?new java.io.File(context.createDeviceProtectedStorageContext().getFilesDir(),"usb-restore"):null;
        command="CLASSPATH="+apk+" exec /system/bin/app_process /system/bin "
            +(usb?UsbLock.class.getName()+" "+quote(journal.getPath()):SystemBars.class.getName()+" "+user);
    }
    private static String quote(String value) { return "'"+value.replace("'","'\\''")+"'"; }
    void recoverUsb() {
        if (!usb || !new java.io.File(journal,"state").exists()) return;
        Jobs.shell.execute(()->{
            if (enabled) return;
            try {
                java.lang.Process restore=new ProcessBuilder("su","-c",command+" restore")
                    .redirectErrorStream(true).start();
                restore.getOutputStream().close();
                if (!restore.waitFor(12,TimeUnit.SECONDS)) restore.destroyForcibly();
            } catch (IOException ignored) { }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
        });
    }
    void setActive(boolean active) {
        if (active && usb && !journal.isDirectory() && !journal.mkdirs()) return;
        if (enabled==active) return;
        enabled=active;
        if (active) task=io.scheduleWithFixedDelay(this::pulse,0,1400,TimeUnit.MILLISECONDS);
        else {
            if (task!=null) task.cancel(false);
            task=null;
            io.execute(this::stop);
            // A pending journal means the first restore was interrupted or Android rejected it.
            if (usb) io.schedule(this::recoverUsb,4,TimeUnit.SECONDS);
        }
    }
    private void pulse() {
        if (!enabled) { stop(); return; }
        long now=SystemClock.elapsedRealtime();
        try {
            if (child==null || !child.isAlive()) {
                stop();
                if (now-lastStart<(usb?8000:12000)) return;
                lastStart=now;
                child=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
                java.lang.Process running=child;
                io.execute(()->{
                    Thread reader=new Thread(()->{
                        try (java.io.InputStream stream=running.getInputStream()) {
                            byte[] buffer=new byte[512];
                            while (stream.read(buffer)!=-1) { }
                        } catch (IOException ignored) { }
                    },"SimpleLock root output");
                    reader.setDaemon(true);
                    reader.start();
                });
                heartbeat=child.getOutputStream();
            }
            if (enabled) { heartbeat.write(1); heartbeat.flush(); }
        } catch (IOException | RuntimeException e) { stop(); }
    }
    private void stop() {
        if (heartbeat!=null) {
            // A stop byte also reaches helpers on root managers that keep stdin open after EOF.
            try {
                heartbeat.write(0);
                heartbeat.flush();
            } catch (IOException ignored) { }
            try { heartbeat.close(); } catch (IOException ignored) { }
            heartbeat=null;
        }
        if (child!=null) {
            java.lang.Process old=child;
            io.schedule(()->{ if (old.isAlive()) old.destroy(); },usb?12000:850,TimeUnit.MILLISECONDS);
        }
        child=null;
    }
}
