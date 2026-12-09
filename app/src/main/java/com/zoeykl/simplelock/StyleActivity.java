package com.zoeykl.simplelock;

import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import java.io.File;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import com.zoeykl.simplelock.GlassOptions.Metric;
import com.zoeykl.simplelock.GlassOptions.Tone;
import static com.zoeykl.simplelock.GlassOptions.Metric.*;
import static com.zoeykl.simplelock.Design.Part.*;

public final class StyleActivity extends SettingsPage {
    private String page="",assetKey="";
    private boolean font,changePage;
    private int keyIndex=-1;
    private static final int PICK=4, IMPORT=5, EXPORT=6;
    private boolean themeBusy;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if (b==null) page=getIntent().getStringExtra("page")==null?"":getIntent().getStringExtra("page");
        if (b!=null) { page=b.getString("page",""); assetKey=b.getString("asset",""); font=b.getBoolean("font"); keyIndex=b.getInt("keyIndex",-1); }
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b); b.putString("page",page); b.putString("asset",assetKey); b.putBoolean("font",font); b.putInt("keyIndex",keyIndex);
    }
    private void open(String id) { keyIndex=-1; page=id; changePage=true; render(); }
    @Override public void onBackPressed() {
        if (page.isEmpty()) super.onBackPressed();
        else open(parentPage());
    }

    private String parentPage() {
        switch (page) {
            case "glass.header.panel": case "glass.header.status": case "glass.header.clock": return "glass.header";
            case "glass.slider.channel": case "glass.slider.handle": case "glass.slider.label": return "glass.slider";
            case "CLOCK": case "ANALOG": case "DATE": return "classic.clock";
            case "WEATHER_ICON": case "WEATHER": case "SMS": case "NOTICES": case "OWNER": return "classic.info";
            case "TRACK": case "THUMB": case "HANDLE_ICON": case "SLIDE_LABEL": case "TARGET": return "classic.slider";
            case "PANEL": case "PIN_STATUS": case "KEY": case "KEY_LABEL": return "classic.pin";
            default: return "";
        }
    }
    @Override void render() {
        boolean preserve=!changePage; changePage=false;
        boolean glass=p.getBoolean(GlassStyle.ENABLED,false);
        if (glass && !page.isEmpty() && !page.equals("background") && !page.equals("themes") && !page.startsWith("glass.")) {
            page="";
            preserve=false;
        } else if (!glass && page.startsWith("glass.")) {
            page="";
            preserve=false;
        }
        if (page.isEmpty()) {
            begin("Appearance",glass?"Customize Glass and its wallpaper.":"Customize the lock face and PIN pad.",preserve);
            row("Preview lock face",glass?"Sample charging state":"Sample weather and counts",()->preview(false),true);
            section("Style");
            String[] styles={"Classic","Glass"};
            row("Lock screen style",styles[glass?1:0]+" · Choose the overall lock-screen layout",()->choice("Lock screen style",styles,glass?1:0,
                mode->p.edit().putBoolean(GlassStyle.ENABLED,mode==1).apply()));
            row("Themes","Presets, import and export",()->open("themes"));
            row("Wallpaper","Image, preset and scaling",()->open("background"));
            if (glass) {
                row("Header, status bar and clock","Panels, clock styles and display options",()->open("glass.header"));
                row("Footer","Height, transparency and color",()->open("glass.footer"));
                row("Slider","Channel, handle and caption",()->open("glass.slider"));
                row("Battery","Size, position and bar colors",()->open("glass.battery"));
                row("Keypads and ICE","Shared PIN and in-call keypad appearance",()->open("glass.pin"));
            } else {
                row("Clock and date","Clock type, time, and date",()->open("classic.clock"));
                row("Weather and information","Weather, counters and owner message",()->open("classic.info"));
                row("Slider","Track, handle, caption and gesture",()->open("classic.slider"));
                row("Keypads","Shared PIN and in-call keypad appearance",()->open("classic.pin"));
            }
            return;
        }
        if (page.equals("themes")) {
            begin("Themes","",preserve);
            themeActions();
            return;
        }
        if (page.startsWith("classic.")) {
            renderClassicGroup(preserve);
            return;
        }
        if (page.equals("background")) {
            begin(glass?"Lock wallpaper":"Background","",preserve); previewRow(false);
            if (!glass) {
                Design design=new Design(this);
                colour("Top color","top",Design.hex(design.top));
                colour("Bottom color","bottom",Design.hex(design.bottom));
            }
            list("Preset wallpaper",Themes.WALLPAPER_PRESET,Themes.WALLPAPER_NAMES,Themes.WALLPAPER_IDS);
            assetRow("Custom wallpaper","wallpaper",false);
            if (!p.getString("wallpaper","").isEmpty()) note("The custom image takes priority over the preset wallpaper.");
            String[] fits={"Crop","Fit","Stretch"}; String current=p.getString("fit","Crop");
            row("Image scaling",current+" · Crop, fit, or stretch the wallpaper to the display",()->choice("Image scaling",fits,Arrays.asList(fits).indexOf(current),
                n->p.edit().putString("fit",fits[n]).apply()));
            if (!glass) colour("Tint behind PIN pad","veil","A8000000");
            return;
        }
        if (glass) { renderGlass(preserve); return; }
        Design.Part a=Design.Part.valueOf(page); Design.Look base=new Design.Look(p,a);
        Design.Look s=keyIndex<0?base:new Design.Look(p,a,Design.keyPrefix(keyIndex),base);
        begin(a.title,context(a),preserve); previewRow(a.keypad());
        if (a==KEY || a==KEY_LABEL) {
            String[] labels=new String[Design.KEY_NAMES.length+1]; labels[0]="All keys";
            System.arraycopy(Design.KEY_NAMES,0,labels,1,Design.KEY_NAMES.length);
            row("Apply style to",labels[keyIndex+1]+" · Edit all keys or an individual key",()->choice("Apply style to",labels,keyIndex+1,i->keyIndex=i-1));
        }
        if (a==ANALOG) { analogControls(s); return; }
        if (a.optional()) togglePref("Visible",key(a,"visible"),true,"Show this element on the lock screen");
        boolean flip=a==CLOCK && p.getBoolean("clock.flip",false);
        if (a.hasFrame()) {
            section("Recessed panel");
            togglePref("Recessed panel",key(a,"frame"),true,"Put a shaded panel and rim behind this text");
            if (p.getBoolean(key(a,"frame"),true)) {
                Design.Look track=new Design.Look(p,TRACK);
                colour("Panel fill",key(a,"frameFill"),Design.hex(GlassOptions.opacity(track.fill,215)));
                colour("Panel rim color",key(a,"frameEdge"),Design.hex(track.edge));
                numeric("Panel rim width",key(a,"frameLine"),1.5f,0,12,"dp");
                numeric("Panel corner radius",key(a,"frameRadius"),12,0,100,"dp");
            }
        }
        if (a==WEATHER_ICON) note("Built-in icons use the selected fill and outline. Custom artwork keeps its original colors.");
        if (a==CLOCK) pattern("Time format","clock.pattern","","System 12/24-hour setting");
        if (a==DATE) pattern("Date format","date.pattern","EEEE, MMMM d","EEEE, MMMM d");
        if (a==SLIDE_LABEL) caption("Caption","slide.label","Slide to unlock",false);
        if (a==SMS) caption("Caption","sms.label","Unread SMS  ·  {count}",true);
        if (a==NOTICES) caption("Caption","notice.label","Notifications  ·  {count}",true);
        if (a==PIN_STATUS) caption("Prompt","pin.label","Enter PIN",false);
        section("Position and dimensions");
        numeric(a==THUMB?"Start inset":"Horizontal position",key(a,"x"),s.x,0,a==THUMB?25:100,"%");
        numeric("Vertical position",key(a,"y"),s.y,0,100,"%");
        float minW=a==TRACK?40:a==PANEL?55:a==KEY?45:5;
        numeric("Width",key(a,"w"),s.w,minW,a==THUMB?45:100,"%");
        float minH=a==PANEL?230:a==TRACK?38:a==KEY?24:12;
        numeric("Height",key(a,"h"),s.h,minH,a==PANEL?660:240,"dp");
        if (a.kind!=Design.Kind.SURFACE) numeric(a.kind==Design.Kind.TYPE?"Font size":"Icon size",key(a,"size"),s.size,
            5,a.kind==Design.Kind.TYPE?200:120,a.kind==Design.Kind.TYPE?"sp":"dp");
        section("Paint and artwork");
        colour(a.kind==Design.Kind.TYPE?"Text fill":"Fill color",key(a,"fill"),Design.hex(s.fill));
        if (flip) {
            Design.Look track=new Design.Look(p,TRACK);
            colour("Flip card tint","CLOCK.cardFill",Design.hex(track.fill));
            colour("Flip card edge","CLOCK.cardEdge",Design.hex(track.edge));
        } else {
            colour("Outline color",key(a,"edge"),Design.hex(s.edge));
            numeric("Outline width",key(a,"line"),s.line,0,12,"dp");
        }
        if (a.kind==Design.Kind.SURFACE) numeric("Corner radius",key(a,"radius"),s.radius,0,100,"dp");
        if (!flip) assetRow(a.kind==Design.Kind.ICON?"Custom icon":"Background image",key(a,"image"),false);
        if (a.kind==Design.Kind.TYPE) {
            section("Typography");
            String[] aligns={"Left","Center","Right"};
            row("Alignment",aligns[s.align]+" · Place the content within its box",()->choice("Text alignment",aligns,s.align,i->p.edit().putInt(key(a,"align"),i).apply()));
            String[] names={"Roboto","Roboto Light","Roboto Medium","Condensed","Serif","Monospace","Casual","Cursive"};
            String[] families={"sans-serif","sans-serif-light","sans-serif-medium","sans-serif-condensed","serif","monospace","casual","cursive"};
            fontChoice("Font family",key(a,"font"),key(a,"fontFile"),names,families,s.font);
            assetRow("Import font",key(a,"fontFile"),true);
        }
        if (a==TRACK) {
            section("Gesture");
            numeric("Unlock threshold","threshold",66.6667f,50,100,"%");
            togglePref("Drag right to left","reverse",false,"Start the handle on the right and unlock by dragging left");
            togglePref("Haptic feedback","haptic",true,"Vibrate when grabbing the handle and unlocking");
        }
        section("Defaults");
        row("Restore this element","Reset this element’s appearance to its defaults",()->dialog().setTitle("Restore "+a.title.toLowerCase(java.util.Locale.getDefault())+"?")
            .setNegativeButton("Cancel",null).setPositiveButton("Restore",(dialog,which)->{ if (usable()) restore(a); }).show());
    }
    private void renderClassicGroup(boolean preserve) {
        switch (page) {
            case "classic.clock":
                begin("Clock and date","",preserve);
                boolean analog=p.getBoolean("clock.analog",false);
                boolean flip=p.getBoolean("clock.flip",false);
                String[] modes={"Digital","Analog","Flip"};
                int selected=flip?2:analog?1:0;
                row("Clock type",modes[selected]+" · Choose digits, hands, or animated cards",()->choice("Clock type",modes,selected,
                    mode->p.edit().putBoolean("clock.analog",mode==1).putBoolean("clock.flip",mode==2).apply()));
                row(modes[selected]+" clock","Size, position and colors",()->open(selected==1?ANALOG.name():CLOCK.name()));
                parts(DATE);
                break;
            case "classic.info":
                begin("Weather and information","",preserve);
                parts(WEATHER_ICON,WEATHER,SMS,NOTICES,OWNER);
                break;
            case "classic.slider":
                begin("Slider","",preserve);
                parts(TRACK,THUMB,HANDLE_ICON,SLIDE_LABEL,TARGET);
                break;
            case "classic.pin":
                begin("Keypads","The PIN pad and in-call keypad share the same style controls.",preserve);
                previewRow(true);
                previewCallPad();
                parts(PANEL,PIN_STATUS,KEY,KEY_LABEL);
                break;
            default: open(""); break;
        }
    }

    private void previewCallPad() {
        row("Preview in-call keypad","Show the keypad without making a call",()->
            dialog().setTitle("In-call keypad").setView(new CallPad(this,null)).setPositiveButton("Close",null).show());
    }

    private void themeActions() {
        row("Color presets","Matching colors and wallpaper for Classic and Glass",()->choice("Color presets",Themes.PRESETS,-1,
            index->Themes.preset(this,index)));
        row("Import theme","Replace appearance with a saved theme",()->themeDocument(false));
        row("Export theme","Save appearance and artwork",()->themeDocument(true));
    }

    private void renderGlass(boolean preserve) {
        switch (page) {
            case "glass.header":
                begin("Header, status bar and clock","",preserve);
                row("Header panel","Height, colors and transparency",()->open("glass.header.panel"));
                row("Status bar","Visibility, height and colors",()->open("glass.header.status"));
                row("Clock and date","Styles, sizing, colors and typography",()->open("glass.header.clock"));
                break;
            case "glass.header.panel":
                begin("Header panel","",preserve);
                previewRow(false);
                metric(HEADER_HEIGHT);
                transparency(HEADER_TRANSPARENCY);
                tones(Tone.HEADER,Tone.HEADER_RIM);
                break;
            case "glass.header.status":
                begin("Status bar","",preserve);
                previewRow(false);
                togglePref("Show status bar",GlassOptions.STATUS_VISIBLE,true,"Battery and notification count");
                if (p.getBoolean(GlassOptions.STATUS_VISIBLE,true)) {
                    metric(STATUS_HEIGHT);
                    tones(Tone.STATUS_SURFACE,Tone.STATUS_TEXT);
                }
                break;
            case "glass.header.clock":
                begin("Clock and date","",preserve);
                previewRow(false);
                list("Clock style",GlassOptions.CLOCK_STYLE,GlassOptions.CLOCK_STYLES,GlassOptions.CLOCK_STYLES);
                metrics(CLOCK_SIZE,CLOCK_Y,DATE_SIZE,DATE_Y);
                tones(Tone.CLOCK,Tone.DATE);
                if (GlassOptions.CLOCK_STYLES[1].equals(p.getString(GlassOptions.CLOCK_STYLE,GlassOptions.CLOCK_STYLES[0])))
                    tones(Tone.FLIP_CARD,Tone.FLIP_EDGE);
                fontChoice("Clock font",GlassOptions.CLOCK_FONT,GlassOptions.CLOCK_FONT_FILE,
                    GlassOptions.FONTS,GlassOptions.FAMILIES,GlassOptions.FAMILIES[0]);
                assetRow("Import clock font",GlassOptions.CLOCK_FONT_FILE,true);
                pattern("Time format",GlassOptions.CLOCK_PATTERN,"","System 12/24-hour setting");
                pattern("Date format",GlassOptions.DATE_PATTERN,"EEEE, MMMM d","EEEE, MMMM d");
                break;
            case "glass.footer":
                begin("Footer","",preserve);
                previewRow(false);
                metric(FOOTER_HEIGHT);
                transparency(FOOTER_TRANSPARENCY);
                tones(Tone.FOOTER,Tone.FOOTER_RIM);
                break;
            case "glass.slider":
                begin("Slider","",preserve);
                previewRow(false);
                row("Channel","Fit, artwork, shape and colors",()->open("glass.slider.channel"));
                row("Handle","Shape, size and arrow colors",()->open("glass.slider.handle"));
                row("Caption","Text, shimmer, color and size",()->open("glass.slider.label"));
                break;
            case "glass.slider.channel":
                begin("Slider channel","",preserve);
                previewRow(false);
                list("Channel shape",GlassOptions.CHANNEL_SHAPE,GlassOptions.SHAPES,GlassOptions.SHAPES);
                metrics(CHANNEL_WIDTH,CHANNEL_HEIGHT,CHANNEL_Y);
                assetRow("Channel background image",GlassOptions.CHANNEL_IMAGE,false);
                if (!p.getString(GlassOptions.CHANNEL_IMAGE,"").isEmpty()) {
                    list("Channel image scaling",GlassOptions.CHANNEL_FIT,GlassOptions.IMAGE_FITS,GlassOptions.IMAGE_FITS);
                    metric(CHANNEL_IMAGE_OPACITY);
                }
                tones(Tone.CHANNEL,Tone.CHANNEL_RIM);
                break;
            case "glass.slider.handle":
                begin("Slider handle","",preserve);
                previewRow(false);
                list("Handle shape",GlassOptions.HANDLE_SHAPE,GlassOptions.SHAPES,GlassOptions.SHAPES);
                metric(HANDLE_SIZE);
                tones(Tone.HANDLE,Tone.HANDLE_RIM,Tone.ARROW);
                break;
            case "glass.slider.label":
                begin("Slider caption","",preserve);
                previewRow(false);
                caption("Slider text",GlassOptions.SLIDER_TEXT,"Slide to unlock",false);
                togglePref("Text shimmer",GlassOptions.SLIDER_SHIMMER,true,"Sweep a highlight across the caption");
                metric(LABEL_SIZE);
                tones(Tone.SLIDE_LABEL);
                break;
            case "glass.battery":
                begin("Battery","",preserve);
                previewRow(false);
                list("Show battery",GlassOptions.BATTERY_VISIBILITY,GlassOptions.VISIBILITIES,GlassOptions.VISIBILITIES);
                metrics(BATTERY_WIDTH,BATTERY_HEIGHT,BATTERY_Y,CHARGE_DIM);
                tones(Tone.SHELL,Tone.FILLED,Tone.LOW,Tone.UNLIT,Tone.POWER_TEXT);
                break;
            case "glass.pin":
                begin("Keypads and ICE","The PIN pad and in-call keypad share the same style controls.",preserve);
                previewRow(true);
                previewCallPad();
                metrics(PIN_WIDTH,PIN_HEIGHT);
                tones(Tone.PIN_VEIL,Tone.PIN_PANEL,Tone.PIN_KEY,Tone.PIN_PRESS,Tone.PIN_TEXT,Tone.ICE);
                break;
            default: open(""); return;
        }
        if (page.equals("glass.header") || page.equals("glass.slider")) return;
        row("Restore this section","Reset the controls on this page to their defaults",()->dialog().setTitle("Restore this section’s defaults?")
            .setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->{
                if (usable()) restoreGlassSection();
            }).show());
    }

    private void restoreGlassSection() {
        String[] keys;
        switch (page) {
            case "glass.header.panel":
                keys=keys(new Metric[]{HEADER_HEIGHT,HEADER_TRANSPARENCY},new Tone[]{Tone.HEADER,Tone.HEADER_RIM});
                break;
            case "glass.header.status":
                keys=keys(new Metric[]{STATUS_HEIGHT},new Tone[]{Tone.STATUS_SURFACE,Tone.STATUS_TEXT},GlassOptions.STATUS_VISIBLE);
                break;
            case "glass.header.clock":
                Assets.use(this,GlassOptions.CLOCK_FONT_FILE,null);
                keys=keys(new Metric[]{CLOCK_SIZE,DATE_SIZE,CLOCK_Y,DATE_Y},
                    new Tone[]{Tone.CLOCK,Tone.DATE,Tone.FLIP_CARD,Tone.FLIP_EDGE},
                    GlassOptions.CLOCK_STYLE,GlassOptions.CLOCK_FONT,GlassOptions.CLOCK_PATTERN,GlassOptions.DATE_PATTERN);
                break;
            case "glass.footer":
                keys=keys(new Metric[]{FOOTER_HEIGHT,FOOTER_TRANSPARENCY},new Tone[]{Tone.FOOTER,Tone.FOOTER_RIM});
                break;
            case "glass.slider.channel":
                Assets.use(this,GlassOptions.CHANNEL_IMAGE,null);
                keys=keys(new Metric[]{CHANNEL_WIDTH,CHANNEL_HEIGHT,CHANNEL_Y,CHANNEL_IMAGE_OPACITY},
                    new Tone[]{Tone.CHANNEL,Tone.CHANNEL_RIM},GlassOptions.CHANNEL_FIT,GlassOptions.CHANNEL_SHAPE);
                break;
            case "glass.slider.handle":
                keys=keys(new Metric[]{HANDLE_SIZE},new Tone[]{Tone.HANDLE,Tone.HANDLE_RIM,Tone.ARROW},GlassOptions.HANDLE_SHAPE);
                break;
            case "glass.slider.label":
                keys=keys(new Metric[]{LABEL_SIZE},new Tone[]{Tone.SLIDE_LABEL},GlassOptions.SLIDER_TEXT,GlassOptions.SLIDER_SHIMMER);
                break;
            case "glass.battery":
                keys=keys(new Metric[]{BATTERY_WIDTH,BATTERY_HEIGHT,BATTERY_Y,CHARGE_DIM},
                    new Tone[]{Tone.SHELL,Tone.FILLED,Tone.LOW,Tone.UNLIT,Tone.POWER_TEXT},GlassOptions.BATTERY_VISIBILITY);
                break;
            case "glass.pin":
                keys=keys(new Metric[]{PIN_WIDTH,PIN_HEIGHT},
                    new Tone[]{Tone.PIN_VEIL,Tone.PIN_PANEL,Tone.PIN_KEY,Tone.PIN_PRESS,Tone.PIN_TEXT,Tone.ICE});
                break;
            default: return;
        }
        SharedPreferences.Editor edit=p.edit();
        for (String key:keys) edit.remove(key);
        edit.apply();
        render();
    }

    private static String[] keys(Metric[] metrics,Tone[] tones,String... values) {
        String[] keys=Arrays.copyOf(values,values.length+metrics.length+tones.length);
        int index=values.length;
        for (Metric metric:metrics) keys[index++]=metric.key;
        for (Tone tone:tones) keys[index++]=tone.key;
        return keys;
    }

    private void metric(Metric item) { numeric(item.title,item.key,item.initial,item.min,item.max,item.unit); }
    private void metrics(Metric... items) { for (Metric item:items) metric(item); }
    private void tones(Tone... items) { for (Tone item:items) colour(item.title,item.key,item.initial); }

    private void transparency(Metric item) {
        percentageSlider(item.title,item.key,item.initial);
    }

    private void fontChoice(String title,String familyKey,String assetKey,String[] labels,String[] values,String fallback) {
        int selected=Math.max(0,Arrays.asList(values).indexOf(p.getString(familyKey,fallback)));
        String current=p.getString(assetKey,"").isEmpty()?labels[selected]:"Imported font";
        row(title,current+" · Choose the typeface used to draw the text",()->choice(title,labels,selected,i->{
            clearAsset(assetKey);
            p.edit().putString(familyKey,values[i]).apply();
        }));
    }

    private void list(String title,String key,String[] labels,String[] values) {
        int current=Math.max(0,Arrays.asList(values).indexOf(p.getString(key,values[0])));
        String help;
        switch (key) {
            case Themes.WALLPAPER_PRESET: help="Choose the bundled artwork shown when no custom wallpaper is set"; break;
            case GlassOptions.CLOCK_STYLE: help="Choose plain digits or animated split cards"; break;
            case GlassOptions.CHANNEL_SHAPE: help="Change the outline of the slider channel"; break;
            case GlassOptions.HANDLE_SHAPE: help="Change the outline of the moving handle"; break;
            case GlassOptions.CHANNEL_FIT: help="Crop, fit, or stretch the channel image"; break;
            case GlassOptions.BATTERY_VISIBILITY: help="Control when battery information is shown"; break;
            default: throw new IllegalArgumentException(key);
        }
        row(title,labels[current]+" · "+help,()->choice(title,labels,current,index->p.edit().putString(key,values[index]).apply()));
    }

    private void analogControls(Design.Look s) {
        togglePref("Visible","ANALOG.visible",true,"Show the analog clock on the lock screen");
        section("Position and size");
        numeric("Horizontal position","ANALOG.x",s.x,0,100,"%");
        numeric("Vertical position","ANALOG.y",s.y,0,100,"%");
        numeric("Width","ANALOG.w",s.w,5,100,"%");
        numeric("Height","ANALOG.h",s.h,12,400,"dp");
        section("Dial");
        colour("Dial fill","ANALOG.fill",Design.hex(s.fill));
        colour("Rim color","ANALOG.edge",Design.hex(s.edge));
        numeric("Rim width","ANALOG.line",s.line,0,12,"dp");
        togglePref("Tick marks","ANALOG.ticks",true,"Draw marks around the dial");
        togglePref("Numerals","ANALOG.numbers",true,"Show numbers around the dial");
        togglePref("Seconds hand","ANALOG.seconds",true,"Show the hand that counts seconds");
        Design design=new Design(this);
        for (int i=0;i<AnalogClock.COLOR_KEYS.length;i++) colour(AnalogClock.COLOR_LABELS[i]+" color",
            ANALOG.key(AnalogClock.COLOR_KEYS[i]),AnalogClock.defaultColor(design,i));
        section("Hands");
        String[] names={"Hour","Minute","Second"};
        for (int i=0;i<names.length;i++) {
            numeric(names[i]+" hand width",ANALOG.key(AnalogClock.WIDTH_KEYS[i]),AnalogClock.WIDTHS[i],.5f,12,"dp");
            numeric(names[i]+" hand length",ANALOG.key(AnalogClock.LENGTH_KEYS[i]),AnalogClock.LENGTHS[i],15,96,"%");
        }
        row("Restore analog clock defaults","Reset the dial and hands to their defaults",()->dialog().setTitle("Restore analog clock defaults?")
            .setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->{ if (usable()) restore(ANALOG); }).show());
    }
    private String key(Design.Part a,String field) { return Design.keyPrefix(keyIndex)+a.key(field); }
    private void clearAsset(String key) {
        Assets.use(this,key,null);
        if (keyIndex>=0) p.edit().putString(key,"").apply();
    }
    private void restore(Design.Part a) {
        Assets.use(this,key(a,"image"),null); Assets.use(this,key(a,"fontFile"),null);
        SharedPreferences.Editor e=p.edit();
        for (String k:p.getAll().keySet()) if (k.startsWith(Design.keyPrefix(keyIndex)+a.name()+".")) e.remove(k);
        if (a==CLOCK) e.remove("clock.pattern"); if (a==DATE) e.remove("date.pattern");
        if (a==SMS) e.remove("sms.label"); if (a==NOTICES) e.remove("notice.label");
        if (a==PIN_STATUS) e.remove("pin.label"); if (a==SLIDE_LABEL) e.remove("slide.label");
        if (a==TRACK) e.remove("threshold").remove("reverse").remove("haptic");
        e.apply(); render();
    }
    private String context(Design.Part a) {
        if (a==THUMB || a==SLIDE_LABEL || a==TARGET) return "Position is relative to the slider track.";
        if (a==HANDLE_ICON) return "Position is relative to the sliding handle.";
        if (a==KEY) return "Size and position apply within each keypad cell.";
        if (a==KEY_LABEL) return "Position is relative to each PIN key.";
        if (a==PIN_STATUS) return "Position is relative to the PIN panel.";
        return "Position is relative to the usable screen area.";
    }
    private void previewRow(boolean pin) {
        row(pin?"Preview PIN pad":"Preview lock face",pin?"Try the keypad with these settings":"Try your appearance and slide gesture",()->preview(pin),true);
    }
    private void parts(Design.Part... which) {
        for (Design.Part a:which) row(a.title,"Edit this element’s appearance and placement",()->open(a.name()));
    }
    private void pattern(String title,String key,String standard,String hint) {
        String value=p.getString(key,standard);
        row(title,(value.isEmpty()?hint:value)+" · Set how this value is formatted",()->ask(title,"Examples: HH:mm, h:mm a, EEEE, MMM d",value,
            InputType.TYPE_CLASS_TEXT,text->{
                if (key.startsWith("glass.") && text.length()>120) return "Enter up to 120 characters";
                if (!text.isEmpty()) try { DateTimeFormatter.ofPattern(text).format(ZonedDateTime.now()); }
                catch (RuntimeException ex) { return "Invalid date or time pattern"; }
                if (text.isEmpty()) p.edit().remove(key).apply(); else p.edit().putString(key,text).apply();
                return null;
            }));
    }
    private void caption(String title,String key,String standard,boolean count) {
        String value=p.getString(key,standard);
        row(title,value+" · "+(count?"Use {count} to show the live count":"Change the wording shown on the lock screen"),()->ask(title,count?"{count} inserts the number":standard,value,InputType.TYPE_CLASS_TEXT,text->{
            if (text.isEmpty() || text.length()>90) return "Enter 1 to 90 characters";
            if (count && !text.contains("{count}")) return "Include {count} in the caption";
            p.edit().putString(key,text).apply(); return null;
        }));
    }
    private void assetRow(String label,String key,boolean isFont) {
        String baseKey=keyIndex<0?key:key.substring(Design.keyPrefix(keyIndex).length());
        boolean present=!p.getString(key,p.getString(baseKey,"")).isEmpty();
        row(label,present?"Imported · tap to replace or remove":isFont?"Choose a TTF or OTF file":"Choose an image",()->{
            if (!present) pick(key,isFont);
            else dialog().setTitle(label).setItems(new String[]{"Replace","Remove"},(d,i)->{
                if (!usable()) return;
                if (i==0) pick(key,isFont); else { clearAsset(key); render(); }
            }).show();
        });
    }
    private void pick(String key,boolean isFont) {
        assetKey=key; font=isFont;
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(isFont?"*/*":"image/*");
        try { startActivityForResult(i,PICK); } catch (ActivityNotFoundException e) { toast("File picker unavailable"); }
    }
    private void themeDocument(boolean export) {
        if (themeBusy) return;
        Intent picker=new Intent(export?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(export?"application/zip":"*/*");
        if (export) picker.putExtra(Intent.EXTRA_TITLE,"SimpleLock-theme.zip");
        try { startActivityForResult(picker,export?EXPORT:IMPORT); }
        catch (ActivityNotFoundException e) { toast("File picker unavailable"); }
    }
    private void transferTheme(Uri uri,boolean export) {
        if (themeBusy) return;
        themeBusy=true;
        Context context=getApplicationContext();
        int generation=Store.generation();
        java.util.Map<String,?> snapshot=p.getAll();
        Jobs.data.execute(()->{
            Themes.Import imported=null;
            boolean success=false;
            try {
                if (export) Themes.write(context,uri,snapshot); else imported=Themes.read(context,uri);
                success=true;
            } catch (Exception ignored) { }
            Themes.Import theme=imported;
            boolean readOk=success;
            Jobs.main.post(()->{
                themeBusy=false;
                if (!usable() || generation!=Store.generation()) { if (theme!=null) theme.discard(); return; }
                boolean done=readOk && (theme==null || theme.apply(context));
                if (!done && theme!=null) theme.discard();
                toast(done?(export?"Theme exported":"Theme imported"):(export?"Could not export theme":"Could not import theme"));
                render();
            });
        });
    }
    @Override protected void onActivityResult(int request,int result,Intent intent) {
        super.onActivityResult(request,result,intent);
        if ((request==IMPORT || request==EXPORT) && result==RESULT_OK && intent!=null && intent.getData()!=null && usable()) {
            if (request==IMPORT) dialog().setTitle("Replace current appearance?")
                .setNegativeButton("Cancel",null).setPositiveButton("Import",(d,w)->transferTheme(intent.getData(),false)).show();
            else transferTheme(intent.getData(),true);
            return;
        }
        if (request!=PICK || result!=RESULT_OK || intent==null || intent.getData()==null || assetKey.isEmpty() || !usable()) return;
        String key=assetKey; Uri uri=intent.getData(); boolean isFont=font; assetKey="";
        int generation=Store.generation(); Context c=getApplicationContext();
        Jobs.data.execute(()->{
            try {
                File file=Assets.read(c,uri,isFont,key.equals("wallpaper") || key.equals(GlassOptions.CHANNEL_IMAGE));
                Jobs.main.post(()->{
                    if (generation==Store.generation() && !Store.locked(c)) Assets.use(c,key,file);
                    else file.delete();
                    if (usable()) render();
                });
            } catch (Exception e) { Jobs.main.post(()->{ if (usable()) toast("Could not import that "+(isFont?"font":"image")); }); }
        });
    }
}
