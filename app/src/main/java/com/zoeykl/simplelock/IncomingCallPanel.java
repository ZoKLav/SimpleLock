package com.zoeykl.simplelock;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telecom.TelecomManager;
import android.telecom.VideoProfile;
import android.telephony.TelephonyManager;
import android.view.WindowManager;
import android.widget.Toast;

/** Call actions leave the underlying lock face and its guards in place. */
final class IncomingCallPanel {
    private final Context context;
    private AlertDialog dialog;
    private boolean handled;
    private String displayedCaller;

    IncomingCallPanel(Context context) {
        this.context=context;
    }

    static boolean allowed(Context context) {
        return context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED
            && context.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS)==PackageManager.PERMISSION_GRANTED;
    }

    void refresh(boolean visible,Runnable beforeShow) {
        if (!visible || !Store.locked(context)) {
            close();
            return;
        }
        if (!ringing()) {
            handled=false;
            close();
            return;
        }
        if (handled) return;

        TelecomManager telecom=context.getSystemService(TelecomManager.class);
        if (telecom==null) return;
        String caller=NoticeService.ringingCaller(telecom);
        if (dialog!=null) {
            if (!java.util.Objects.equals(caller,displayedCaller)) {
                displayedCaller=caller;
                dialog.setMessage(message(caller));
            }
            return;
        }
        beforeShow.run();
        try {
            dialog=IceContacts.dialog(context,new AlertDialog.Builder(context)
                .setTitle("Incoming call")
                .setMessage(message(caller))
                .setCancelable(false)
                .setPositiveButton("Answer",null)
                .setNegativeButton("Decline",null)
                .setNeutralButton("Return to lock",(d,w)->{ handled=true; close(); }));
            displayedCaller=caller;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->respond(telecom,true));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->respond(telecom,false));
        } catch (WindowManager.BadTokenException | SecurityException ignored) {
            close();
        }
    }

    void close() {
        if (dialog!=null) {
            dialog.dismiss();
            dialog=null;
        }
        displayedCaller=null;
    }

    private String message(String caller) {
        return caller==null?"Caller details unavailable":caller;
    }

    @SuppressWarnings("deprecation")
    private boolean ringing() {
        if (!allowed(context)) return false;
        TelephonyManager phone=context.getSystemService(TelephonyManager.class);
        if (phone==null) return false;
        try { return phone.getCallState()==TelephonyManager.CALL_STATE_RINGING; }
        catch (RuntimeException ignored) { return false; }
    }

    @SuppressWarnings("deprecation")
    private void respond(TelecomManager telecom,boolean answer) {
        if (!Store.locked(context) || !ringing()) {
            close();
            return;
        }
        try {
            if (answer) telecom.acceptRingingCall(VideoProfile.STATE_AUDIO_ONLY);
            else if (!telecom.endCall()) {
                Toast.makeText(context,"The phone could not decline this call",Toast.LENGTH_SHORT).show();
                return;
            }
            handled=true;
            close();
        } catch (RuntimeException e) {
            Toast.makeText(context,"The phone could not handle this call",Toast.LENGTH_SHORT).show();
        }
    }
}
