package com.zoeykl.simplelock;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telecom.TelecomManager;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;
import org.json.*;
import java.util.ArrayList;
import java.util.List;

final class IceContacts {
    static final int LIMIT=8;
    static final class Contact {
        final String name,number;
        Contact(String name,String number) { this.name=name; this.number=number; }
    }
    static List<Contact> read(Context c) {
        List<Contact> contacts=new ArrayList<>();
        try {
            JSONArray rows=new JSONArray(Store.of(c).getString("ice.contacts","[]"));
            for (int i=0;i<Math.min(rows.length(),LIMIT);i++) {
                JSONObject row=rows.getJSONObject(i);
                String name=row.getString("name"), number=row.getString("number");
                if (!name.isEmpty() && name.length()<=36 && number.equals(normalize(number))) contacts.add(new Contact(name,number));
            }
        } catch (JSONException ignored) { }
        return contacts;
    }
    static void save(Context c,List<Contact> contacts) {
        JSONArray rows=new JSONArray();
        try {
            for (Contact contact:contacts) rows.put(new JSONObject().put("name",contact.name).put("number",contact.number));
        } catch (JSONException e) { throw new IllegalStateException(e); }
        Store.of(c).edit().putString("ice.contacts",rows.toString()).apply();
    }
    static String normalize(String value) {
        String digits=value.trim().replaceAll("[ ()\\-.]","");
        return digits.matches("\\+?[0-9]{3,15}")?digits:"";
    }
    static boolean enabled(Context c) {
        return Store.of(c).getBoolean("ice.enabled",false) && !read(c).isEmpty();
    }
    static AlertDialog dialog(Context c,AlertDialog.Builder builder) {
        AlertDialog dialog=builder.create();
        Window window=dialog.getWindow();
        if (window!=null) {
            if (!(c instanceof Activity)) window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        dialog.show();
        if (window!=null) {
            window.getDecorView().setSystemUiVisibility(Windows.IMMERSIVE);
        }
        return dialog;
    }
    static void call(Context c,Contact approved) {
        if (!Store.locked(c) || !enabled(c)) return;
        boolean stillApproved=false;
        for (Contact current:read(c)) {
            if (current.name.equals(approved.name) && current.number.equals(approved.number)) stillApproved=true;
        }
        if (!stillApproved) return;
        TelecomManager telecom=c.getSystemService(TelecomManager.class);
        if (telecom==null || c.checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(c,"ICE calling is unavailable",Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            telecom.placeCall(Uri.fromParts("tel",approved.number,null),new Bundle());
        } catch (RuntimeException e) { Toast.makeText(c,"Could not place the call",Toast.LENGTH_SHORT).show(); }
    }
    private IceContacts() {}
}
