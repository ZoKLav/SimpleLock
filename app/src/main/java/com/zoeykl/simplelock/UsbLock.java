package com.zoeykl.simplelock;

import android.os.IBinder;
import android.os.Process;
import android.os.SystemClock;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** Root process. All USB state is obtained from Android before making changes. */
public final class UsbLock {
    private static final String ADB="adb_enabled";
    private static final long ADB_START_WAIT_MS=1800, USB_APPLY_WAIT_MS=1200;
    private final Object usb;
    private final Method getCurrent,getUnlocked,setUnlocked,setCurrent;
    private final File journal;
    private boolean closing;

    private UsbLock(File journal) throws Exception {
        this.journal=journal;
        IBinder binder=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class)
            .invoke(null,"usb");
        Class<?> api=Class.forName("android.hardware.usb.IUsbManager");
        usb=Class.forName(api.getName()+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
        if (usb==null) throw new IOException("USB service unavailable");
        getCurrent=api.getMethod("getCurrentFunctions");
        getUnlocked=api.getMethod("getScreenUnlockedFunctions");
        setUnlocked=api.getMethod("setScreenUnlockedFunctions",long.class);
        Method apply;
        try { apply=api.getMethod("setCurrentFunctions",long.class,int.class); }
        catch (NoSuchMethodException legacy) { apply=api.getMethod("setCurrentFunctions",long.class); }
        setCurrent=apply;
    }
    public static void main(String[] args) throws Exception {
        if (Process.myUid()!=0 || args.length<1 || args.length>2) return;
        boolean restoreOnly=args.length==2 && args[1].equals("restore");
        if (!restoreOnly && System.in.read()!=1) return;
        File journal=new File(args[0],"state");
        if (!journal.exists() && restoreOnly) return;
        UsbLock lock=new UsbLock(journal);
        try (RandomAccessFile handle=new RandomAccessFile(new File(journal.getParentFile(),"guard"),"rw");
             FileLock unused=handle.getChannel().lock()) {
            if (restoreOnly) lock.restore();
            else lock.hold();
        }
        System.exit(0);
    }
    private void hold() throws Exception {
        if (!journal.exists()) save();
        AtomicLong last=new AtomicLong(System.nanoTime());
        ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
        timer.scheduleAtFixedRate(()->{
            if (System.nanoTime()-last.get()>TimeUnit.SECONDS.toNanos(6)) {
                try { restore(); }
                catch (Exception e) { System.err.println("SimpleLock USB restore pending"); }
                finally { System.exit(0); }
            }
            try { enforce(false); }
            catch (Exception e) { System.err.println("SimpleLock could not refresh USB restriction"); }
        },2,2,TimeUnit.SECONDS);
        try {
            enforce(true);
            while (System.in.read()==1) last.set(System.nanoTime());
        } finally {
            timer.shutdown();
            restore();
        }
    }
    private synchronized void enforce(boolean first) throws Exception {
        if (closing) return;
        String state=adb("get");
        if ("1".equals(state)) {
            adb("put","0");
            if (!"0".equals(adb("get"))) throw new IOException("Android refused to pause USB debugging");
        }
        if (first || (long)getUnlocked.invoke(usb)!=0L) setUnlocked.invoke(usb,0L);
        if (first || (long)getCurrent.invoke(usb)!=0L) apply(0L);
    }
    private void save() throws Exception {
        long current=(long)getCurrent.invoke(usb);
        long unlocked=(long)getUnlocked.invoke(usb);
        String debug=adb("get");
        if (!debug.equals("0") && !debug.equals("1") && !debug.equals("null"))
            throw new IOException("ADB state unavailable");
        File staged=new File(journal.getParentFile(),"pending");
        try (FileOutputStream out=new FileOutputStream(staged)) {
            out.write((current+"\n"+unlocked+"\n"+debug+"\n").getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!staged.renameTo(journal)) throw new IOException("Cannot record previous USB settings");
    }
    private synchronized void restore() throws Exception {
        closing=true;
        if (!journal.exists()) return;
        long current,unlocked; String debug;
        try (BufferedReader input=new BufferedReader(new FileReader(journal))) {
            current=Long.parseLong(input.readLine());
            unlocked=Long.parseLong(input.readLine());
            debug=input.readLine();
            if (!"0".equals(debug) && !"1".equals(debug) && !"null".equals(debug))
                throw new IOException("Invalid saved ADB setting");
        }
        // USB Manager builds the gadget configuration using the current ADB transport state.
        // Restore ADB before asking it to rebuild the gadget.
        Exception debuggingFailure=null;
        try {
            if ("1".equals(debug)) restoreWiredAdb();
        } catch (Exception e) {
            debuggingFailure=e;
        }

        long functions=current==0L?unlocked:current;
        try {
            restoreFunctions(functions,unlocked);
        } catch (Exception e) {
            if (debuggingFailure!=null) e.addSuppressed(debuggingFailure);
            throw e;
        }
        if (debuggingFailure!=null) throw debuggingFailure;
        if (!journal.delete()) System.err.println("Cannot remove SimpleLock USB restore record");
    }
    private static void restoreWiredAdb() throws Exception {
        if (!"1".equals(adb("get"))) {
            adb("put","1");
            if (!"1".equals(adb("get"))) throw new IOException("Android refused to restore USB debugging");
        }

        // A settings write is synchronous. AdbService and the gadget handler process it later.
        // These properties are advisory because vendors can use a different USB stack.
        try {
            Method property=Class.forName("android.os.SystemProperties").getMethod("get",String.class);
            long end=SystemClock.elapsedRealtime()+ADB_START_WAIT_MS;
            do {
                String config=(String)property.invoke(null,"persist.sys.usb.config");
                String daemon=(String)property.invoke(null,"init.svc.adbd");
                if (java.util.Arrays.asList(config.split(",")).contains("adb") && "running".equals(daemon)) return;
                SystemClock.sleep(60);
            } while (SystemClock.elapsedRealtime()<end);
        } catch (ReflectiveOperationException | RuntimeException ignored) { }
    }
    private void restoreFunctions(long functions,long unlocked) throws Exception {
        for (int attempt=0;attempt<2;attempt++) {
            if ((long)getUnlocked.invoke(usb)!=unlocked) setUnlocked.invoke(usb,unlocked);
            apply(functions);
            long end=SystemClock.elapsedRealtime()+USB_APPLY_WAIT_MS;
            do {
                if ((long)getUnlocked.invoke(usb)==unlocked && (long)getCurrent.invoke(usb)==functions) return;
                SystemClock.sleep(65);
            } while (SystemClock.elapsedRealtime()<end);
        }
        throw new IOException("Android did not retain the restored USB mode");
    }
    private void apply(long functions) throws Exception {
        if (setCurrent.getParameterCount()==2) setCurrent.invoke(usb,functions,0);
        else setCurrent.invoke(usb,functions);
    }
    private static String adb(String action,String... value) throws Exception {
        java.util.List<String> args=new java.util.ArrayList<>(java.util.Arrays.asList(
            "/system/bin/settings",action,"global",ADB));
        java.util.Collections.addAll(args,value);
        java.lang.Process process=new ProcessBuilder(args).redirectErrorStream(true).start();
        try {
            if (!process.waitFor(2,TimeUnit.SECONDS)) throw new IOException("Android settings service timeout");
            if (process.exitValue()!=0) throw new IOException("Cannot change Android USB debugging");
            try (BufferedReader input=new BufferedReader(new InputStreamReader(process.getInputStream(),StandardCharsets.UTF_8))) {
                String line=input.readLine();
                return line==null?"":line.trim();
            }
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
    private UsbLock() { throw new AssertionError(); }
}
