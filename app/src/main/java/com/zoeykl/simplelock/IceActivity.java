package com.zoeykl.simplelock;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.List;

public final class IceActivity extends SettingsPage {
    @Override void render() {
        begin("ICE contacts","Approved numbers available from the lock screen.",true);
        togglePref("Show ICE on the lock screen","ice.enabled",false,"Show the ICE button for approved contacts");
        if (checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED)
            row("Allow phone calls","Required to call approved numbers",()->requestPermissions(new String[]{Manifest.permission.CALL_PHONE},31));
        List<IceContacts.Contact> contacts=IceContacts.read(this);
        for (int i=0;i<contacts.size();i++) {
            int index=i;
            IceContacts.Contact contact=contacts.get(i);
            row(contact.name,contact.number,()->edit(contacts,index));
        }
        if (contacts.size()<IceContacts.LIMIT) row("Add approved number","Save a name and number the lock screen can call",()->edit(contacts,-1),true);
        note("Android handles call availability. Unlock for the phone app’s call controls.");
    }
    private void edit(List<IceContacts.Contact> contacts,int index) {
        IceContacts.Contact current=index<0?null:contacts.get(index);
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(8),dp(22),dp(6));
        EditText name=field();
        name.setHint("Name"); name.setSingleLine(true); name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(36)});
        EditText phone=field();
        phone.setHint("Phone number"); phone.setSingleLine(true); phone.setInputType(InputType.TYPE_CLASS_PHONE);
        phone.setFilters(new InputFilter[]{new InputFilter.LengthFilter(36)});
        if (current!=null) { name.setText(current.name); phone.setText(current.number); }
        box.addView(name); box.addView(phone);
        AlertDialog.Builder builder=dialog().setTitle(current==null?"Add approved number":"Edit approved number")
            .setView(box).setPositiveButton("Save",null).setNegativeButton("Cancel",null);
        if (current!=null) builder.setNeutralButton("Remove",(d,w)->{
            if (usable()) { contacts.remove(index); IceContacts.save(this,contacts); render(); }
        });
        AlertDialog dialog=builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if (!usable()) return;
            String label=name.getText().toString().trim(), number=IceContacts.normalize(phone.getText().toString());
            if (label.isEmpty()) { name.setError("Enter a name"); return; }
            if (number.isEmpty()) { phone.setError("Enter a phone number with 3 to 15 digits"); return; }
            IceContacts.Contact saved=new IceContacts.Contact(label,number);
            if (current==null) contacts.add(saved); else contacts.set(index,saved);
            IceContacts.save(this,contacts); dialog.dismiss(); render();
        });
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(request,permissions,results);
        if (usable()) render();
    }
}
