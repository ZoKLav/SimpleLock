package com.zoeykl.simplelock;

import android.os.Process;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

final class RootAccess {
    private static final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
    // Android allocates a distinct 100000-UID range per user/profile.
    private static int user() { return Process.myUid()/100000; }

    static boolean available() { return run("id -u", false,30)==1; }
    static boolean presentLock() {
        return run("/system/bin/am start --user "+user()+
            " --display 0 -n com.zoeykl.simplelock/.WakeActivity",false,10)==1;
    }
    static int unreadSms() {
        return run("/system/bin/content query --user "+user()+
            " --uri content://sms/inbox --projection _id --where 'read=0'",true,10);
    }

    // Commands are fixed above. No user input, PINs, or message bodies enter the shell.
    private static int run(String command,boolean count,int timeoutSeconds) {
        java.lang.Process child=null;
        ScheduledFuture<?> timeout=null;
        try {
            child=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
            java.lang.Process running=child;
            timeout=timer.schedule(running::destroyForcibly,timeoutSeconds,TimeUnit.SECONDS);
            child.getOutputStream().close();
            int rows=0;
            boolean valid=false,error=false;
            try (BufferedReader in=new BufferedReader(new InputStreamReader(child.getInputStream(),StandardCharsets.UTF_8))) {
                String line;
                while ((line=in.readLine())!=null) {
                    String s=line.trim();
                    if (count && s.startsWith("Row:") && s.contains("_id=")) { rows++; valid=true; }
                    if (count && s.equals("No result found.")) valid=true;
                    if (!count && (s.equals("0") || s.startsWith("Starting:"))) valid=true;
                    if (s.startsWith("Error") || s.contains("Exception") || s.contains("Permission Denial"))
                        error=true;
                }
            }
            return child.waitFor()==0 && valid && !error ? (count ? rows : 1) : -1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); return -1;
        } catch (Exception e) { return -1; }
        finally {
            if (timeout!=null) timeout.cancel(false);
            if (child!=null) child.destroy();
        }
    }
    private RootAccess() {}
}
