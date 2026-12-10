package com.zoeykl.simplelock;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.Locale;

abstract class SettingsPage extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private int background, backgroundTop, surface, ink, muted, accent, onAccent, onSurface, surfaceMuted;
    private boolean lightBars;
    private void palette() {
        Design design=new Design(this);
        background=opaque(design.bottom,Color.BLACK);
        int proposedTop=opaque(design.top,background);
        backgroundTop=blend(background,proposedTop,.36f);
        if (Math.abs(Color.luminance(backgroundTop)-Color.luminance(background))>.07f)
            backgroundTop=blend(background,proposedTop,.12f);
        GlassOptions glass=design.glass?new GlassOptions(p):null;
        surface=opaque(glass!=null?glass.color(GlassOptions.Tone.PIN_PANEL):design.get(Design.Part.TRACK).fill,background);
        int wantedInk=opaque(glass!=null?glass.color(GlassOptions.Tone.CLOCK):design.get(Design.Part.CLOCK).fill,background);
        ink=readable(wantedInk,background);
        onSurface=readable(wantedInk,surface);
        muted=readable(blend(ink,background,.23f),background);
        surfaceMuted=readable(blend(onSurface,surface,.23f),surface);
        accent=opaque(glass!=null?glass.color(GlassOptions.Tone.HANDLE):design.get(Design.Part.THUMB).fill,background);
        onAccent=readable(background,accent);
        lightBars=readable(Color.WHITE,background)==Color.BLACK;
    }
    private static int opaque(int fg,int bg) { return blend(bg,fg,Color.alpha(fg)/255f); }
    private static int blend(int a,int b,float amount) {
        return Color.rgb(Math.round(Color.red(a)+(Color.red(b)-Color.red(a))*amount),
            Math.round(Color.green(a)+(Color.green(b)-Color.green(a))*amount),
            Math.round(Color.blue(a)+(Color.blue(b)-Color.blue(a))*amount));
    }
    private static int readable(int color,int background) {
        float base=Color.luminance(background), candidate=Color.luminance(color);
        float ratio=(Math.max(base,candidate)+.05f)/(Math.min(base,candidate)+.05f);
        if (ratio>=4.5f) return color;
        return base>.179f?Color.BLACK:Color.WHITE;
    }
    AlertDialog.Builder dialog() {
        int style=readable(Color.WHITE,surface)==Color.BLACK
            ? android.R.style.Theme_Material_Light_Dialog_Alert : android.R.style.Theme_Material_Dialog_Alert;
        return new AlertDialog.Builder(this,style) {
            @Override public AlertDialog create() {
                AlertDialog dialog=super.create();
                dialog.setOnShowListener(ignored->{
                    Window window=dialog.getWindow();
                    if (window!=null) window.setBackgroundDrawable(new InsetDrawable(rounded(surface,18),dp(22),dp(8),dp(22),dp(8)));
                    for (int button:new int[]{-1,-2,-3}) {
                        Button v=dialog.getButton(button); if (v!=null) v.setTextColor(readable(accent,surface));
                    }
                });
                return dialog;
            }
        };
    }
    EditText field() {
        EditText field=new EditText(this);
        field.setTextColor(onSurface);
        field.setHintTextColor(surfaceMuted);
        field.setBackgroundTintList(ColorStateList.valueOf(readable(accent,surface)));
        return field;
    }
    SharedPreferences p;
    LinearLayout body;
    private static final String SCROLL_POSITION="settings.scroll";
    private ScrollView scroll;
    private int pendingScroll=-1;
    private ViewTreeObserver.OnPreDrawListener scrollRestore;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); p=Store.of(this); p.registerOnSharedPreferenceChangeListener(this);
        if (b!=null) pendingScroll=b.getInt(SCROLL_POSITION,-1);
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(SCROLL_POSITION,scrollPosition());
    }
    private int scrollPosition() {
        if (pendingScroll>=0) return pendingScroll;
        return scroll==null?0:scroll.getScrollY();
    }
    private void cancelScrollRestore() {
        if (scrollRestore==null) return;
        scroll.getViewTreeObserver().removeOnPreDrawListener(scrollRestore);
        scrollRestore=null;
    }
    private void restoreScroll(int position) {
        pendingScroll=position;
        scrollRestore=()->{
            cancelScrollRestore();
            // Restore after the rows, viewport and system insets have been measured.
            scroll.scrollTo(0,position);
            pendingScroll=-1;
            return true;
        };
        scroll.getViewTreeObserver().addOnPreDrawListener(scrollRestore);
    }
    @Override protected void onResume() {
        super.onResume();
        if (!guard()) render();
    }
    boolean guard() {
        if (!Store.locked(this)) return false;
        if (!WatchService.showing()) startActivity(new Intent(this,WakeActivity.class));
        finish(); return true;
    }
    boolean usable() { return !isFinishing() && !isDestroyed() && !Store.locked(this); }
    @Override public void onSharedPreferenceChanged(SharedPreferences prefs,String key) {
        if (Store.locked(this) && !isFinishing()) finish();
    }
    @Override protected void onDestroy() {
        cancelScrollRestore();
        p.unregisterOnSharedPreferenceChangeListener(this);
        super.onDestroy();
    }
    abstract void render();
    int dp(float v) { return Math.round(v*getResources().getDisplayMetrics().density); }
    void begin(String title,String subtitle,boolean preserve) {
        int y=preserve?scrollPosition():0;
        cancelScrollRestore();
        pendingScroll=-1;
        palette();
        scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{backgroundTop,background}));
        getWindow().setStatusBarColor(backgroundTop);
        getWindow().setNavigationBarColor(background);
        if (Build.VERSION.SDK_INT>=30) {
            WindowInsetsController bars=getWindow().getInsetsController();
            int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            int flags=(readable(Color.WHITE,backgroundTop)==Color.BLACK?WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS:0)
                |(lightBars?WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS:0);
            if (bars!=null) bars.setSystemBarsAppearance(flags,mask);
        } else getWindow().getDecorView().setSystemUiVisibility(
            (readable(Color.WHITE,backgroundTop)==Color.BLACK?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0)
            |(lightBars?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        scroll.setVerticalScrollBarEnabled(false);
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(20),dp(20),dp(36)); scroll.addView(body);
        if (Build.VERSION.SDK_INT>=35 && getApplicationInfo().targetSdkVersion>=35) {
            scroll.setOnApplyWindowInsetsListener((view,i)->{
                Rect r=InsetBox.safe(i); scroll.setPadding(r.left,r.top,r.right,r.bottom); return i;
            });
        }
        setContentView(scroll);
        TextView heading=label(title,33,readable(ink,backgroundTop)); heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        body.addView(heading);
        if (!subtitle.isEmpty()) {
            TextView sub=label(subtitle,15,readable(muted,backgroundTop)); sub.setPadding(0,dp(4),0,dp(9)); body.addView(sub);
        }
        if (y>0) restoreScroll(y);
    }
    TextView label(String text,float sp,int color) {
        TextView v=new TextView(this); v.setText(text); v.setTextSize(sp); v.setTextColor(color);
        v.setIncludeFontPadding(false); v.setGravity(Gravity.CENTER_VERTICAL); return v;
    }
    void section(String text) {
        TextView t=label(text,13,readable(accent,backgroundTop)); t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setPadding(dp(2),dp(23),0,dp(8)); body.addView(t);
    }
    GradientDrawable rounded(int color,int radius) {
        GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g;
    }
    void row(String title,String detail,Runnable action) { row(title,detail,action,false); }
    void row(String title,String detail,Runnable action,boolean primary) {
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(13),dp(16),dp(13));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf((onSurface&0xffffff)|0x24000000),
            rounded(primary?accent:surface,13),null));
        card.setMinimumHeight(dp(49)); card.setGravity(Gravity.CENTER_VERTICAL);
        TextView t=label(title,17,primary?onAccent:onSurface); t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        card.addView(t);
        if (!detail.isEmpty()) {
            TextView a=label(detail,13,primary?onAccent:surfaceMuted); a.setPadding(0,dp(4),0,0);
            card.addView(a);
        }
        card.setOnClickListener(v->{ if (usable()) action.run(); }); card.setFocusable(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(5); body.addView(card,lp);
    }
    void toggle(String title,String detail,boolean checked,Runnable action) {
        row(title+(checked?"  ·  On":"  ·  Off"),detail,action);
    }
    void togglePref(String title,String key,boolean standard,String hint) {
        boolean on=p.getBoolean(key,standard);
        toggle(title,hint,on,()->{ p.edit().putBoolean(key,!on).apply(); render(); });
    }
    void note(String text) { TextView v=label(text,13,readable(muted,backgroundTop)); v.setPadding(dp(2),dp(8),dp(2),dp(6)); body.addView(v); }
    void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    void preview(boolean pin) { startActivity(new Intent(this,PreviewActivity.class).putExtra("pin",pin)); }
    interface Validator { String save(String value); }
    void ask(String title,String hint,String initial,int type,Validator validator) {
        LinearLayout holder=new LinearLayout(this); holder.setPadding(dp(22),dp(8),dp(22),0);
        EditText field=field(); field.setSingleLine(true); field.setInputType(type);
        field.setHint(hint); field.setText(initial); field.setSelectAllOnFocus(true); holder.addView(field,-1,-2);
        AlertDialog dialog=dialog().setTitle(title).setView(holder)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.show();
        dialog.getButton(-1).setOnClickListener(v->{
            if (!usable()) { dialog.dismiss(); return; }
            String error=validator.save(field.getText().toString().trim());
            if (error==null) { dialog.dismiss(); render(); } else field.setError(error);
        });
    }
    void choice(String title,String[] values,int selected,java.util.function.IntConsumer result) {
        dialog().setTitle(title).setSingleChoiceItems(values,selected,(d,i)->{
            d.dismiss(); if (usable()) { result.accept(i); render(); }
        }).setNegativeButton("Cancel",null).show();
    }
    static String number(float n) { return n==(int)n?Integer.toString((int)n):String.format(Locale.ROOT,"%.1f",n); }
    void numeric(String title,String key,float standard,float min,float max,String unit) {
        float initial=p.getFloat(key,standard);
        row(title,number(initial)+" "+unit+" · "+numericHelp(title),()->{
            LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL);
            v.setPadding(dp(20),dp(8),dp(20),dp(6));
            EditText value=field(); value.setSingleLine(true);
            value.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            value.setText(number(initial)); value.setSelectAllOnFocus(true); v.addView(value);
            SeekBar bar=new SeekBar(this);
            bar.setProgressTintList(ColorStateList.valueOf(readable(accent,surface)));
            bar.setThumbTintList(ColorStateList.valueOf(readable(accent,surface))); bar.setMax(Math.round((max-min)*10)); bar.setProgress(Math.round((initial-min)*10));
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar b,int i,boolean user) { if (user) value.setText(number(min+i/10f)); }
                public void onStartTrackingTouch(SeekBar bar){} public void onStopTrackingTouch(SeekBar bar){}
            });
            v.addView(bar,-1,dp(45)); v.addView(label(number(min)+" – "+number(max)+" "+unit,13,surfaceMuted));
            AlertDialog dialog=dialog().setTitle(title).setView(v)
                .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
            dialog.show(); dialog.getButton(-1).setOnClickListener(b->{
                try {
                    float n=Float.parseFloat(value.getText().toString());
                    if (!Float.isFinite(n)||n<min||n>max) throw new NumberFormatException();
                    if (usable()) p.edit().putFloat(key,n).apply();
                    dialog.dismiss(); if (usable()) render();
                } catch (NumberFormatException e) { value.setError("Enter "+number(min)+" to "+number(max)); }
            });
        });
    }
    private static String numericHelp(String title) {
        String name=title.toLowerCase(Locale.ROOT);
        if (name.equals("unlock threshold")) return "Distance along the track needed to unlock";
        if (name.equals("start inset")) return "Space between the handle’s starting point and the track edge";
        if (name.equals("channel position in footer")) return "Move the channel up or down inside the footer";
        if (name.contains("position in header")) return "Move this text up or down within the header";
        if (name.contains("vertical position")) return "Move up or down within the available space";
        if (name.contains("horizontal position")) return "Move left or right within the available space";
        if (name.contains("corner radius")) return "Higher values round the corners";
        if (name.contains("rim width") || name.contains("outline width")) return "Set the border thickness";
        if (name.contains("opacity")) return "Control how strongly the image shows through";
        if (name.contains("dim")) return "Darken the wallpaper while plugged in";
        if (name.endsWith("hand length")) return "Set how far the hand reaches from the dial center";
        if (name.endsWith("hand width")) return "Set how thick the hand is";
        if (name.equals("handle size")) return "Set the handle size relative to the slider channel";
        if (name.endsWith("width")) return "Set how much horizontal space this occupies";
        if (name.endsWith("height")) return "Set how much vertical space this occupies";
        if (name.equals("icon size")) return "Scale the icon inside its box";
        if (name.equals("clock size")) return "Scale the clock digits or flip cards";
        return "Scale the text inside its box";
    }

    void percentageSlider(String title,String key,float standard) {
        float initial=p.getFloat(key,standard);
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(12),dp(16),dp(8));
        card.setBackground(rounded(surface,13));
        TextView caption=label(title+"  ·  "+number(initial)+"%",16,onSurface);
        card.addView(caption);
        card.addView(label("Fade the glass surface while keeping its controls visible",13,surfaceMuted));
        SeekBar slider=new SeekBar(this);
        slider.setContentDescription(title);
        slider.setMax(100);
        slider.setProgress(Math.round(initial));
        ColorStateList tint=ColorStateList.valueOf(readable(accent,surface));
        slider.setProgressTintList(tint);
        slider.setThumbTintList(tint);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar,int value,boolean fromUser) {
                if (!fromUser || !usable()) return;
                caption.setText(title+"  ·  "+value+"%");
                p.edit().putFloat(key,value).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        card.addView(slider,-1,dp(42));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(5);
        body.addView(card,lp);
    }

    private static String colourHelp(String title) {
        String name=title.toLowerCase(Locale.ROOT);
        if (name.equals("top color") || name.equals("bottom color")) return "Color at this end of the wallpaper gradient";
        if (name.contains("outline") || name.contains("edge") || name.contains("rim")) return "Color of the border";
        if (name.contains("wallpaper") || name.contains("behind pin")) return "Tint over the wallpaper while entering a PIN";
        if (name.contains("pressed")) return "Color of a key while it is held down";
        if (name.contains("text")) return "Color of the lettering";
        return "Color applied to "+name.replaceFirst(" (color|tint|fill)$","");
    }

    void colour(String title,String key,String standard) {
        String raw=p.getString(key,standard); int rgba=Design.color(raw);
        row(title,"#"+Design.hex(rgba)+" · "+colourHelp(title),()->{
            LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(22),dp(8),dp(22),dp(6));
            EditText entry=field(); entry.setSingleLine(true); entry.setText(Design.hex(rgba)); entry.setSelectAllOnFocus(true);
            box.addView(entry); box.addView(label("RRGGBB or AARRGGBB, including opacity",13,surfaceMuted));
            LinearLayout palette=new LinearLayout(this); box.addView(palette);
            String[] colors={Design.hex(background),Design.hex(surface),Design.hex(accent),Design.hex(ink),"FF000000","00000000"};
            for (String hex:colors) {
                Button chip=new Button(this); chip.setContentDescription("#"+hex);
                GradientDrawable shape=rounded(Design.color(hex),15); shape.setStroke(dp(1),surfaceMuted); chip.setBackground(shape);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(30),1); lp.setMargins(dp(2),dp(8),dp(2),0);
                palette.addView(chip,lp); chip.setOnClickListener(v->entry.setText(hex));
            }
            AlertDialog dialog=dialog().setTitle(title).setView(box).setPositiveButton("Save",null)
                .setNegativeButton("Cancel",null).create(); dialog.show();
            dialog.getButton(-1).setOnClickListener(v->{
                String hex=entry.getText().toString().trim().replaceFirst("^#","");
                if (!hex.matches("(?i)[0-9a-f]{6}([0-9a-f]{2})?")) { entry.setError("Use 6 or 8 hexadecimal digits"); return; }
                if (usable()) p.edit().putString(key,Design.hex(Design.color(hex))).apply();
                dialog.dismiss(); if (usable()) render();
            });
        });
    }
}
