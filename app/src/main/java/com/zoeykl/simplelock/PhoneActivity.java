package com.zoeykl.simplelock;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telecom.Call;
import android.telecom.TelecomManager;
import android.telecom.VideoProfile;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

/** Android's default dialer role requires an ordinary dial screen for unlocked use. */
public final class PhoneActivity extends SettingsPage {
    private Call shownCall;
    private final Runnable tick=new Runnable() {
        @Override public void run() {
            if (guard()) return;
            if (shownCall!=PhoneCallService.current() || (shownCall!=null && shownState!=shownCall.getState())) render();
            Jobs.main.postDelayed(this,350);
        }
    };
    private int shownState;

    @Override protected void onResume() {
        super.onResume();
        if (!isFinishing()) Jobs.main.post(tick);
    }
    @Override protected void onPause() {
        Jobs.main.removeCallbacks(tick);
        super.onPause();
    }

    @Override void render() {
        shownCall=PhoneCallService.current();
        Call call=shownCall;
        shownState=call==null?Call.STATE_DISCONNECTED:call.getState();
        begin("Phone","",true);
        if (call!=null && !Intent.ACTION_DIAL.equals(getIntent().getAction())) {
            if (shownState==Call.STATE_RINGING) {
                row("Answer","Pick up this call",()->call.answer(VideoProfile.STATE_AUDIO_ONLY));
                row("Decline","Reject this call",()->call.reject(false,null));
            } else {
                if (shownState==Call.STATE_ACTIVE) body.addView(new CallPad(this,call),-1,-2);
                row("Hang up","End this call",call::disconnect);
            }
            return;
        }
        EditText number=field();
        number.setInputType(InputType.TYPE_CLASS_PHONE);
        number.setSingleLine(true);
        number.setHint("Phone number");
        Uri data=getIntent().getData();
        if (data!=null && "tel".equals(data.getScheme())) number.setText(data.getSchemeSpecificPart());
        body.addView(number);
        row("Call","Dial this number",()->{
            String target=number.getText().toString().replaceAll("[ ()\\-.]","");
            if (!target.matches("\\+?[0-9]{2,15}")) {
                number.setError("Enter a phone number");
                return;
            }
            if (checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CALL_PHONE},1);
                return;
            }
            try {
                getSystemService(TelecomManager.class).placeCall(Uri.fromParts("tel",target,null),new Bundle());
                setIntent(new Intent(this,PhoneActivity.class));
            } catch (RuntimeException e) {
                Toast.makeText(this,"Could not place the call",Toast.LENGTH_SHORT).show();
            }
        });
    }
}
