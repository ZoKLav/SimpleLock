package com.zoeykl.simplelock;

import android.os.Binder;
import android.os.IBinder;
import java.lang.reflect.Method;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** Entry point for an app_process child. Window restrictions belong to its Binder token. */
public final class SystemBars {
    public static void main(String[] args) throws Exception {
        if (android.os.Process.myUid()!=0 || args.length!=1) return;
        int user=Integer.parseInt(args[0]);
        Class<?> manager=Class.forName("android.os.ServiceManager");
        IBinder service=(IBinder)manager.getMethod("getService",String.class).invoke(null,"statusbar");
        if (service==null) throw new IllegalStateException("Status bar service unavailable");
        Class<?> api=Class.forName("com.android.internal.statusbar.IStatusBarService");
        Object proxy=Class.forName(api.getName()+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,service);
        Method disable=api.getMethod("disableForUser",int.class,IBinder.class,String.class,int.class);
        Method disable2=api.getMethod("disable2ForUser",int.class,IBinder.class,String.class,int.class);
        Class<?> flags=Class.forName("android.app.StatusBarManager");
        int nav=flag(flags,"DISABLE_EXPAND")|flag(flags,"DISABLE_HOME")|flag(flags,"DISABLE_BACK")
            |flag(flags,"DISABLE_RECENT")|flag(flags,"DISABLE_SEARCH");
        int shade=flag(flags,"DISABLE2_NOTIFICATION_SHADE")|flag(flags,"DISABLE2_QUICK_SETTINGS");
        // Wait for the parent before changing any system state.
        if (System.in.read()!=1) return;
        AtomicLong heartbeat=new AtomicLong(System.nanoTime());
        ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
        timer.scheduleAtFixedRate(()->{
            if (System.nanoTime()-heartbeat.get()>TimeUnit.SECONDS.toNanos(6)) System.exit(0);
        },1,1,TimeUnit.SECONDS);
        Binder token=new Binder();
        String owner="com.zoeykl.simplelock";
        try {
            disable.invoke(proxy,nav,token,owner,user);
            disable2.invoke(proxy,shade,token,owner,user);
            // An already-open shade must also close. Signature varies across Android releases.
            try {
                api.getMethod("collapsePanels").invoke(proxy);
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
            System.out.println("SIMPLELOCK_BARS_ACTIVE");
            while (System.in.read()==1) heartbeat.set(System.nanoTime());
        } finally {
            try { disable.invoke(proxy,0,token,owner,user); }
            finally {
                try { disable2.invoke(proxy,0,token,owner,user); }
                finally { timer.shutdownNow(); }
            }
        }
        System.exit(0);
    }
    private static int flag(Class<?> flags,String name) throws ReflectiveOperationException {
        return flags.getField(name).getInt(null);
    }
    private SystemBars() {}
}
