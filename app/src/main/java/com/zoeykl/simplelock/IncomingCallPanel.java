package com.zoeykl.simplelock;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telecom.TelecomManager;
import android.telecom.Call;
import android.telecom.VideoProfile;
import android.telephony.TelephonyManager;
import android.view.WindowManager;
import android.widget.Toast;

/** Call actions leave the underlying lock face and its guards in place. */
final class IncomingCallPanel {
    private final Context context;
    private AlertDialog dialog;
    private boolean handled;
    private boolean showingActiveCall;
    private String displayedCaller;
    private Call managedCall;
    private int managedState;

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
        Call call=PhoneCallService.current();
        if (call!=null) {
            refreshManaged(call,beforeShow);
            return;
        }
        if (managedCall!=null) close();
        int state=callState();
        boolean activeCall=state==TelephonyManager.CALL_STATE_OFFHOOK;
        if (!activeCall && state!=TelephonyManager.CALL_STATE_RINGING) {
            handled=false;
            close();
            return;
        }
        if (dialog!=null && showingActiveCall!=activeCall) close();
        if (!activeCall && handled) return;

        TelecomManager telecom=context.getSystemService(TelecomManager.class);
        if (telecom==null) return;
        String caller=activeCall?null:NoticeService.ringingCaller(telecom);
        if (dialog!=null) {
            if (!java.util.Objects.equals(caller,displayedCaller)) {
                displayedCaller=caller;
                dialog.setMessage(message(caller));
            }
            return;
        }
        beforeShow.run();
        try {
            AlertDialog.Builder builder=new AlertDialog.Builder(context)
                .setCancelable(false);
            if (activeCall) {
                dialog=IceContacts.dialog(context,builder
                    .setTitle("Call in progress")
                    .setMessage("SimpleLock is still locked.")
                    .setPositiveButton("Hang up",null));
                showingActiveCall=true;
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->hangUp(telecom));
                return;
            }
            dialog=IceContacts.dialog(context,builder
                .setTitle("Incoming call")
                .setMessage(message(caller))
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
        showingActiveCall=false;
        managedCall=null;
    }

    private void refreshManaged(Call call,Runnable beforeShow) {
        int state=call.getState();
        if (dialog!=null && managedCall==call && managedState==state) return;
        close();
        beforeShow.run();
        boolean ringing=state==Call.STATE_RINGING;
        boolean active=state==Call.STATE_ACTIVE;
        try {
            AlertDialog.Builder builder=new AlertDialog.Builder(context)
                .setTitle(ringing?"Incoming call":"Call in progress").setCancelable(false);
            if (ringing) {
                Call.Details details=call.getDetails();
                String label=details==null || details.getHandle()==null
                    || details.getHandlePresentation()!=TelecomManager.PRESENTATION_ALLOWED
                    ?null:details.getHandle().getSchemeSpecificPart();
                builder.setMessage(message(label)).setPositiveButton("Answer",null).setNegativeButton("Decline",null);
            } else {
                if (active) builder.setView(new CallPad(context,call));
                else builder.setMessage("Waiting for the call to connect.");
                builder.setNegativeButton("Hang up",null);
            }
            dialog=IceContacts.dialog(context,builder);
            managedCall=call;
            managedState=state;
            if (ringing) dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v->perform(call,state,()->call.answer(VideoProfile.STATE_AUDIO_ONLY)));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setOnClickListener(v->perform(call,state,()->{
                    if (ringing) call.reject(false,null); else call.disconnect();
                }));
            Design design=new Design(context);
            GlassOptions glass=design.glass?new GlassOptions(Store.of(context)):null;
            int ink=glass==null?design.get(Design.Part.KEY_LABEL).fill:glass.color(GlassOptions.Tone.PIN_TEXT);
            int fill=glass==null?design.get(Design.Part.PANEL).fill:glass.color(GlassOptions.Tone.PIN_PANEL);
            if (dialog.getWindow()!=null) dialog.getWindow().setBackgroundDrawable(
                new android.graphics.drawable.ColorDrawable(0xff000000|(fill&0xffffff)));
            if (ringing) dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ink);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ink);
        } catch (WindowManager.BadTokenException | SecurityException ignored) { close(); }
    }

    private void perform(Call call,int state,Runnable action) {
        if (!Store.locked(context) || PhoneCallService.current()!=call || call.getState()!=state) return;
        try { action.run(); }
        catch (RuntimeException e) { Toast.makeText(context,"The phone could not handle this call",Toast.LENGTH_SHORT).show(); }
    }

    private String message(String caller) {
        return caller==null?"Caller details unavailable":caller;
    }

    @SuppressWarnings("deprecation")
    private int callState() {
        if (!allowed(context)) return TelephonyManager.CALL_STATE_IDLE;
        TelephonyManager phone=context.getSystemService(TelephonyManager.class);
        if (phone==null) return TelephonyManager.CALL_STATE_IDLE;
        try { return phone.getCallState(); }
        catch (RuntimeException ignored) { return TelephonyManager.CALL_STATE_IDLE; }
    }

    @SuppressWarnings("deprecation")
    private void respond(TelecomManager telecom,boolean answer) {
        if (!Store.locked(context) || callState()!=TelephonyManager.CALL_STATE_RINGING) {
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

    @SuppressWarnings("deprecation")
    private void hangUp(TelecomManager telecom) {
        if (!Store.locked(context) || callState()!=TelephonyManager.CALL_STATE_OFFHOOK) return;
        try {
            if (telecom.endCall()) return;
        } catch (RuntimeException ignored) { }
        Toast.makeText(context,"The phone could not end this call",Toast.LENGTH_SHORT).show();
    }
}
