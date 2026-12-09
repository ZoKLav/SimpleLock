package com.zoeykl.simplelock;

import android.Manifest;
import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;
import java.util.List;
import java.util.Locale;

public final class HomeActivity extends SettingsPage {
    private boolean awaitOverlay,pinWork,rootWork;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); if (b!=null) awaitOverlay=b.getBoolean("awaitOverlay");
    }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putBoolean("awaitOverlay",awaitOverlay); }
    @Override protected void onResume() {
        super.onResume(); if (!usable()) return;
        if (awaitOverlay) {
            awaitOverlay=false;
            if (Settings.canDrawOverlays(this)) enable();
        } else if (Store.armed(this)) {
            try { WatchService.start(this,null); } catch (RuntimeException e) { toast("The screen watcher could not start"); }
        }
    }
    @Override void render() {
        begin("SimpleLock",Store.armed(this)?"Lock on wake is enabled.":"Lock on wake is off.",true);
        boolean armed=Store.armed(this),root=p.getBoolean("root",false);
        boolean glass=p.getBoolean(GlassStyle.ENABLED,false);
        row(armed?"Pause lock on wake":"Enable lock on wake",
            armed?"The lock appears when the screen wakes.":"Use the slide lock on the main display.",
            ()->{ if (armed) pauseLock(); else if (Settings.canDrawOverlays(this) || root) enable(); else overlay(true); },true);
        if (armed) {
            row("Lock now","Show SimpleLock immediately",()->WatchService.start(this,WatchService.LOCK));
            if (adminActive() && !getSystemService(KeyguardManager.class).isDeviceSecure()) {
                row("Lock and turn off screen","Turn off the display and prepare SimpleLock for wake",()->{
                    try { getSystemService(DevicePolicyManager.class).lockNow(); }
                    catch (SecurityException e) { toast("Device administrator access is unavailable"); }
                });
            }
        }
        row("Preview lock face",glass?"Try your Glass layout.":"Try the slider with sample weather and counts.",()->preview(false));
        section("Appearance"); row("Customize appearance",glass?"Glass panels, slider, battery and wallpaper":"Background, clock, indicators, slider and PIN pad",
            ()->startActivity(new Intent(this,StyleActivity.class)));
        row("Lock wallpaper",p.getString("wallpaper","").isEmpty()?"Choose a custom image":"Change wallpaper",
            ()->startActivity(new Intent(this,StyleActivity.class).putExtra("page","background")));
        if (!glass) row("Owner message",p.getString("owner.message","").isEmpty()?"Add a message to the lock screen":"Edit the lock screen message",this::editOwner);
        section("Passcode");
        if (!Pin.set(this)) row("Set passcode","Ask for a PIN or passcode after sliding.",this::newPin);
        else {
            row("Change passcode","Enter your current passcode before choosing a new one",()->verifyThen(this::newPin));
            row("Remove passcode","Return to slide-only unlocking.",()->verifyThen(()->{ Pin.remove(this); render(); }));
        }
        section("Emergency contacts");
        row("ICE contacts","Manage approved numbers for the lock screen",
            ()->startActivity(new Intent(this,IceActivity.class)));
        android.app.role.RoleManager role=getSystemService(android.app.role.RoleManager.class);
        if (role!=null && role.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)) {
            boolean selected=role.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER);
            row("In-call keypad",selected?"Enabled · SimpleLock is your default Phone app":
                "Make SimpleLock your default Phone app to send keypad tones while locked",()->{
                    if (!selected) startActivityForResult(role.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER),19);
                    else if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED
                        && android.os.Build.VERSION.SDK_INT>=33) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},20);
                    } else toast("The keypad appears during an active call");
                });
        }
        weatherSettings(glass);
        section("Access");
        row("Display over other apps",Settings.canDrawOverlays(this)?"Allowed · show the lock over other apps":"Allow SimpleLock to appear over other apps",()->overlay(false));
        counterSettings(glass);
        row("Incoming calls",IncomingCallPanel.allowed(this)
            ?"Allowed · answer or decline from the lock screen"
            :"Allow phone access to answer or decline from the lock screen",()->{
                if (!IncomingCallPanel.allowed(this)) requestPermissions(new String[]{
                    Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS},17);
                else toast("Incoming call controls are enabled");
            });
        row("Watcher notification","Silent status notification · managed by Android",this::watcherNotificationSettings);
        section("Root");
        toggle("Root assist","Can open SimpleLock on wake if the overlay is unavailable.",root,this::rootToggle);
        if (root) {
            togglePref("Restrict wired USB while locked","rootUsb",false,
                "Switch to charging and pause wired debugging. Restore your USB mode on unlock.");
            togglePref("Restrict system bars","rootBars",true,"Restrict navigation, the shade and Quick Settings while locked.");
            if (!glass) togglePref("Root SMS count","rootSms",false,"Query unread inbox IDs if the SMS permission is unavailable.");
        }
        section("Optional access");
        row("Wake detection accessibility service","Adds display-state checks. Android may reserve the power button.",
            ()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        row("Device administrator",adminActive()?"Enabled · tap to remove":"Adds the turn-off-screen action",this::toggleAdmin);
        section("About"); note("Developed by ZoeyKL");
    }
    private void weatherSettings(boolean glass) {
        section("Weather");
        if (glass) togglePref("Show weather in Glass",GlassOptions.WEATHER_VISIBLE,false,
            "Show a centered weather icon and conditions on the Glass lock screen");
        row("Weather location",p.getString("place","Choose a city or coordinates")+" · Set the location used for weather",this::placeDialog);
        String[] units={"Celsius","Fahrenheit"}; boolean f=p.getBoolean("fahrenheit",false);
        row("Temperature unit",units[f?1:0]+" · Choose how temperatures are displayed",()->choice("Temperature unit",units,f?1:0,
            i->p.edit().putBoolean("fahrenheit",i==1).apply()));
        note("Weather data by Open-Meteo · CC BY 4.0");
    }
    private void counterSettings(boolean glass) {
        boolean listener=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(
            new ComponentName(this,NoticeService.class));
        row("Notification access",listener?"Allowed · notification counts and available caller labels"
            :"Allow notification counts and available caller labels",()->{
            try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (ActivityNotFoundException e) { toast("Notification access settings unavailable"); }
        });
        if (glass) return;
        boolean sms=checkSelfPermission(Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED;
        row("SMS inbox access",sms?"Allowed · counts unread SMS":"Request access to count unread SMS",()->{
            if (!sms) requestPermissions(new String[]{Manifest.permission.READ_SMS},12);
            else toast("SMS inbox access is allowed");
        });
    }
    private ComponentName admin() { return new ComponentName(this,AdminReceiver.class); }
    private boolean adminActive() { return getSystemService(DevicePolicyManager.class).isAdminActive(admin()); }
    private void toggleAdmin() {
        if (adminActive()) {
            getSystemService(DevicePolicyManager.class).removeActiveAdmin(admin());
            render();
        } else {
            Intent intent=new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin())
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"Allows SimpleLock to turn the screen off on request.");
            try { startActivity(intent); } catch (ActivityNotFoundException e) { toast("Device administrator settings unavailable"); }
        }
    }
    private void editOwner() {
        LinearLayout box=fields();
        EditText message=field();
        message.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        message.setMinLines(3);
        message.setMaxLines(7);
        message.setHint("Message shown on the lock screen");
        message.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1000)});
        message.setText(p.getString("owner.message",""));
        box.addView(message);
        dialog().setTitle("Owner message").setView(box)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",(dialog,which)->{
                if (!usable()) return;
                String value=message.getText().toString().trim();
                if (value.isEmpty()) p.edit().remove("owner.message").apply();
                else p.edit().putString("owner.message",value).apply();
                render();
            }).show();
    }
    private void watcherNotificationSettings() {
        NotificationManager manager=getSystemService(NotificationManager.class);
        boolean hasChannel=manager.getNotificationChannel(WatchService.CHANNEL)!=null && manager.areNotificationsEnabled();
        Intent intent=new Intent(hasChannel?Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS:Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName());
        if (hasChannel) intent.putExtra(Settings.EXTRA_CHANNEL_ID,WatchService.CHANNEL);
        try { startActivity(intent); } catch (ActivityNotFoundException e) { toast("Notification settings unavailable"); }
    }
    private void enable() {
        Store.rememberBoot(this,p.edit()).putBoolean("armed",true).putBoolean("locked",false)
            .remove("boot.lock").commit();
        try { WatchService.start(this,null); }
        catch (RuntimeException e) { p.edit().putBoolean("armed",false).commit(); toast("Could not start the screen watcher"); }
        render();

    }
    private void pauseLock() {
        p.edit().putBoolean("armed",false).putBoolean("locked",false).remove("boot.lock").commit();
        stopService(new Intent(this,WatchService.class)); render();
    }
    private void overlay(boolean enableAfter) {
        awaitOverlay=enableAfter;
        try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))); }
        catch (ActivityNotFoundException e) { awaitOverlay=false; toast("Overlay settings unavailable"); }
    }
    private void rootToggle() {
        if (rootWork) return;
        if (p.getBoolean("root",false)) {
            p.edit().putBoolean("root",false).remove("rootSms").apply();
            if (Store.armed(this) && !Settings.canDrawOverlays(this)) { pauseLock(); toast("Lock on wake paused"); }
            render(); return;
        }
        rootWork=true; toast("Requesting root access");
        int generation=Store.generation();
        Jobs.shell.execute(()->{
            boolean ok=RootAccess.available();
            Jobs.main.post(()->{
                rootWork=false; if (!usable() || generation!=Store.generation()) return;
                if (ok) p.edit().putBoolean("root",true).apply(); else toast("Root access was unavailable");
                render();
            });
        });
    }
    private EditText secret(String hint) {
        EditText f=field(); f.setSingleLine(true); f.setHint(hint);
        f.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        f.setImeOptions(f.getImeOptions()|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Pin.MAX_LENGTH)});
        f.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        f.setSaveEnabled(false); return f;
    }
    private LinearLayout fields() {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(8),dp(22),0); return box;
    }
    private AlertDialog secureDialog(String title,LinearLayout fields,String action) {
        AlertDialog d=dialog().setTitle(title).setView(fields).setNegativeButton("Cancel",null)
            .setPositiveButton(action,null).create();
        if (d.getWindow()!=null) d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show(); return d;
    }
    private void newPin() {
        if (pinWork) return;
        LinearLayout box=fields(); EditText first=secret("New passcode · 4 to 32 characters"),again=secret("Confirm passcode");
        box.addView(first); box.addView(again);
        AlertDialog d=secureDialog("Set passcode",box,"Save");
        d.getButton(-1).setOnClickListener(v->{
            String value=first.getText().toString();
            if (!Pin.valid(value)) { first.setError("Use 4–32 characters from the Latin keyboard"); return; }
            if (!value.contentEquals(again.getText())) { again.setError("Passcodes differ"); return; }
            if (pinWork || !usable()) return;
            char[] digits=value.toCharArray(); first.setText(""); again.setText(""); d.dismiss();
            pinWork=true; int generation=Store.generation();
            Jobs.pins.execute(()->{
                Pin.Credential result=null;
                try { result=Pin.create(digits); } catch (Exception ignored) { }
                Pin.Credential credential=result;
                Jobs.main.post(()->{
                    pinWork=false; if (!usable() || generation!=Store.generation()) return;
                    boolean ok=credential!=null && Pin.save(this,credential);
                    toast(ok?"Passcode saved":"Could not save passcode"); render();
                });
            });
        });
    }
    private void verifyThen(Runnable action) {
        if (pinWork) return;
        if (Pin.remaining(this)>0) { toast("Try again in "+Pin.remaining(this)+"s"); return; }
        LinearLayout box=fields(); EditText current=secret("Current passcode"); box.addView(current);
        AlertDialog d=secureDialog("Current PIN",box,"Continue");
        d.getButton(-1).setOnClickListener(v->{
            if (pinWork || !usable()) return;
            char[] value=current.getText().toString().toCharArray(); current.setText(""); d.dismiss(); pinWork=true;
            int generation=Store.generation();
            Jobs.pins.execute(()->{
                boolean ok=Pin.matches(this,value);
                Jobs.main.post(()->{
                    pinWork=false; if (!usable() || generation!=Store.generation()) return;
                    Pin.attempt(this,ok); if (ok) action.run(); else toast("Incorrect passcode");
                });
            });
        });
    }
    private void placeDialog() {
        ask("Weather location","City name or latitude, longitude","",InputType.TYPE_CLASS_TEXT,text->{
            if (text.length()<2) return "Enter a city name or coordinates";
            String[] xy=text.split(",",-1);
            if (xy.length==2) {
                try {
                    double lat=Double.parseDouble(xy[0].trim()),lon=Double.parseDouble(xy[1].trim());
                    if (!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)
                        return "Latitude must be within ±90 and longitude within ±180";
                    choosePlace(new Weather.Place(String.format(Locale.getDefault(),"%.3f, %.3f",lat,lon),lat,lon)); return null;
                } catch (NumberFormatException ignored) { }
            }
            int generation=Store.generation(); toast("Searching for "+text);
            Jobs.data.execute(()->{
                try {
                    List<Weather.Place> items=Weather.search(text);
                    Jobs.main.post(()->{
                        if (!usable() || generation!=Store.generation()) return;
                        if (items.isEmpty()) { toast("No matching places"); return; }
                        String[] labels=new String[items.size()];
                        for (int n=0;n<items.size();n++) labels[n]=items.get(n).label;
                        dialog().setTitle("Choose location").setItems(labels,(d,n)->{
                            if (usable()) choosePlace(items.get(n));
                        }).setNegativeButton("Cancel",null).show();
                    });
                } catch (Exception e) { Jobs.main.post(()->{ if (usable()) toast("Location search unavailable"); }); }
            }); return null;
        });
    }
    private void choosePlace(Weather.Place place) {
        p.edit().putString("place",place.label).putString("coords",place.lat+","+place.lon)
            .remove("weather.cache.place").remove("weather.fetch").apply(); render();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(request,permissions,results);
        if (!usable()) return;
        if (request==12 && (results.length==0 || results[0]!=PackageManager.PERMISSION_GRANTED))
            toast("SMS access unavailable for this installation");
        render();
    }

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request==19 && result==RESULT_OK && android.os.Build.VERSION.SDK_INT>=33
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},20);
        }
    }
}
