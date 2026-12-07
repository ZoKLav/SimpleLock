package com.zoeykl.simplelock;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.widget.Toast;
import java.util.List;
import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import static com.zoeykl.simplelock.Design.Part.*;

final class LockFace extends ViewGroup {
    interface Exit { void close(boolean recovery); }
    private static final String[] KEYS={"1","2","3","4","5","6","7","8","9","⌫","0","↵"};
    private final Context c;
    private final IncomingCallPanel incomingCall;
    private final Exit exit;
    private final boolean preview,reverse;
    private final Design design;
    private final SharedPreferences p;
    private final FaceArt art;
    private final GlassStyle glass;
    private final RectF content=new RectF();
    private final AnalogClock analog;
    private final boolean analogMode;
    private final GlassFlipClock classicFlip;
    private final FaceData data;
    private final float density;
    private final RectF safe=new RectF(), track=new RectF(), thumb=new RectF(), panel=new RectF();
    private static final int KEYBOARD_COLUMNS=10, KEYBOARD_ROWS=5;
    private final RectF[] cells=new RectF[KEYBOARD_COLUMNS*KEYBOARD_ROWS];
    private String[] keys=KEYS;
    private boolean caps,symbols;
    private final Mechanics.Slide slide=new Mechanics.Slide();
    private final Mechanics.Corners corners=new Mechanics.Corners();
    private final SparseArray<PointF> touches=new SparseArray<>();
    private Rect insets=new Rect();
    private final Rect topCutout=new Rect();
    private int waterfallTop,visibleBottom;
    private boolean pin,active=true,cornerStream,busy,leaving;
    private int verification,owner=-1;
    private ValueAnimator returning;
    private final StringBuilder digits=new StringBuilder();
    private String message="";
    private long messageUntil;
    private final DateTimeFormatter clock,date;
    private final String ownerMessage;
    private float ownerScroll,ownerTouchY;
    private AlertDialog iceDialog;
    private final RectF iceBounds=new RectF();
    private boolean observingBattery;
    private final Runnable glassFrame=this::invalidate;
    private PowerReading battery=PowerReading.UNAVAILABLE;
    private final BroadcastReceiver batteryEvents=new BroadcastReceiver() {
        @Override public void onReceive(Context context,Intent state) {
            battery=PowerReading.from(state);
            invalidate();
        }
    };
    private final Runnable tick=new Runnable() {
        @Override public void run() {
            if (!active || !isAttachedToWindow()) return;
            if (!preview && !pin) data.update();
            if (incomingCall!=null) incomingCall.refresh(!leaving,LockFace.this::closeIceDialog);
            invalidate(); postDelayed(this,1000-System.currentTimeMillis()%1000);
        }
    };

    LockFace(Context ctx,boolean preview,boolean startPin,Exit exit) {
        super(ctx); c=ctx; this.preview=preview; this.exit=exit; pin=startPin;
        incomingCall=preview?null:new IncomingCallPanel(ctx);
        p=Store.of(c); ownerMessage=p.getString("owner.message",""); design=new Design(c); art=new FaceArt(c,design);
        glass=design.glass?new GlassStyle(new GlassOptions(p)):null;
        boolean flip=glass==null && p.getBoolean("clock.flip",false);
        analogMode=!flip && p.getBoolean("clock.analog",false);
        analog=new AnalogClock(p,design);
        Design.Look trackStyle=design.get(TRACK);
        int card=Design.color(p.getString("CLOCK.cardFill",Design.hex(trackStyle.fill)));
        int rim=Design.color(p.getString("CLOCK.cardEdge",Design.hex(trackStyle.edge)));
        classicFlip=flip?new GlassFlipClock(new int[]{card,card,card,
            GlassOptions.opacity(card,213),card},rim,design.get(CLOCK).fill):null;
        data=new FaceData(c,design,this::invalidate); density=getResources().getDisplayMetrics().density;
        reverse=glass==null && p.getBoolean("reverse",false);
        String time=p.getString(glass==null?"clock.pattern":GlassOptions.CLOCK_PATTERN,"");
        if (time.isEmpty()) time=android.text.format.DateFormat.is24HourFormat(c)?"HH:mm":"h:mm";
        clock=format(time,"HH:mm"); date=format(p.getString(glass==null?"date.pattern":GlassOptions.DATE_PATTERN,"EEEE, MMMM d"),"EEE, MMM d");
        for (int i=0;i<cells.length;i++) cells[i]=new RectF();
        setWillNotDraw(false); setBackgroundColor(0xff101715);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        active=c.getSystemService(PowerManager.class).isInteractive();
        if (preview) battery=PowerReading.SAMPLE;
        controls();
        Jobs.data.execute(()->{
            Assets a=Assets.load(c,design);
            Jobs.main.post(()->{ art.assets=a; invalidate(); });
        });
    }
    private static DateTimeFormatter format(String pattern,String fallback) {
        try { return DateTimeFormatter.ofPattern(pattern,Locale.getDefault()); }
        catch (IllegalArgumentException e) { return DateTimeFormatter.ofPattern(fallback,Locale.getDefault()); }
    }
    boolean pinVisible() { return pin; }
    void awake(boolean on) {
        active=on;
        if (!on) fresh();
        cadence();
    }
    void fresh() {
        closeIceDialog();
        if (incomingCall!=null) incomingCall.close();
        removeCallbacks(glassFrame);
        if (glass!=null) glass.resetMotion();
        if (classicFlip!=null) classicFlip.reset();
        verification++; busy=false; leaving=false; clearEntry(); caps=symbols=false; message=""; ownerScroll=0;
        corners.clear(); touches.clear(); cornerStream=false;
        owner=-1; if (returning!=null) returning.cancel(); slide.cancel();
        if (pin) { pin=false; controls(); }
        invalidate();
    }
    private void cadence() {
        removeCallbacks(tick);
        if (active && isAttachedToWindow()) {
            if (!preview && !pin) data.start(); else data.stop();
            tick.run();
        } else data.stop();
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (glass!=null && !preview) {
            IntentFilter filter=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Context app=c.getApplicationContext();
            Intent state=Build.VERSION.SDK_INT>=33
                ?app.registerReceiver(batteryEvents,filter,Context.RECEIVER_NOT_EXPORTED)
                :app.registerReceiver(batteryEvents,filter);
            observingBattery=true;
            battery=PowerReading.from(state);
        }
        requestApplyInsets(); cadence();
    }
    @Override protected void onDetachedFromWindow() {
        if (incomingCall!=null) incomingCall.close();
        if (observingBattery) {
            c.getApplicationContext().unregisterReceiver(batteryEvents);
            observingBattery=false;
        }
        closeIceDialog();
        verification++; clearEntry(); corners.clear(); touches.clear(); removeCallbacks(tick);
        removeCallbacks(glassFrame);
        if (returning!=null) returning.cancel(); data.stop(); super.onDetachedFromWindow();
    }
    @Override public WindowInsets onApplyWindowInsets(WindowInsets i) {
        Rect r=InsetBox.safe(i);
        boolean changed=!r.equals(insets);
        insets=r;
        if (glass!=null) {
            DisplayCutout cutout=i.getDisplayCutout();
            Rect bounds=cutout==null?new Rect():cutout.getBoundingRectTop();
            int waterfall=cutout!=null && Build.VERSION.SDK_INT>=30?cutout.getWaterfallInsets().top:0;
            int bottom=InsetBox.visibleBottom(i);
            if (!topCutout.equals(bounds) || waterfallTop!=waterfall || visibleBottom!=bottom) {
                topCutout.set(bounds);
                waterfallTop=waterfall;
                visibleBottom=bottom;
                changed=true;
            }
        }
        if (changed) requestLayout();
        return i;
    }
    private void controls() {
        removeAllViews();
        keys=pin && Pin.usesKeyboard(c)?keyboardKeys():KEYS;
        if (!pin) {
            Button tab=button("Slide to unlock");
            tab.setOnClickListener(v->trigger());
            tab.setOnTouchListener((v,e)->drag(v,e));
            addView(tab);
        } else {
            for (String key:keys) {
                String description=key.equals("⌫")?"Delete character":key.equals("↵")?"Submit passcode":
                    key.equals("⇧")?"Switch letter case":key.equals(" " )?"Space":key;
                Button b=button(description);
                if (key.isEmpty()) b.setVisibility(INVISIBLE);
                b.setOnClickListener(v->press(key));
                addView(b);
            }
        }
        if (!preview && IceContacts.enabled(c)) {
            Button ice=new Button(c);
            ice.setContentDescription("In case of emergency contacts");
            ice.setAllCaps(false);
            if (glass==null) {
                ice.setText("ICE");
                ice.setTextColor(design.get(PIN_STATUS).fill);
                android.graphics.drawable.GradientDrawable chip=new android.graphics.drawable.GradientDrawable();
                chip.setColor(design.get(KEY).fill);
                chip.setCornerRadius(16*density);
                chip.setStroke(Math.max(1,Math.round(density)),design.get(KEY).edge);
                ice.setBackground(chip);
            } else {
                ice.setBackgroundColor(Color.TRANSPARENT);
                ice.setStateListAnimator(null);
                ice.setOnFocusChangeListener((v,f)->invalidate());
                ice.setOnTouchListener((v,e)->{ postInvalidateOnAnimation(); return false; });
            }
            ice.setOnClickListener(v->openIceDialog());
            addView(ice);
        }
        requestLayout(); invalidate();
    }
    private void closeIceDialog() {
        if (iceDialog!=null) { iceDialog.dismiss(); iceDialog=null; }
    }
    private void openIceDialog() {
        if (!active || !Store.locked(c) || !IceContacts.enabled(c)) return;
        corners.clear();
        List<IceContacts.Contact> contacts=IceContacts.read(c);
        String[] labels=new String[contacts.size()];
        for (int i=0;i<contacts.size();i++) labels[i]=contacts.get(i).name;
        showIceDialog(new AlertDialog.Builder(c).setTitle("In case of emergency")
            .setItems(labels,(dialog,index)->confirmIceCall(contacts.get(index)))
            .setNegativeButton("Close",null));
    }
    private void confirmIceCall(IceContacts.Contact contact) {
        if (!active || !Store.locked(c)) return;
        showIceDialog(new AlertDialog.Builder(c).setTitle("Call "+contact.name+"?")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Call",(dialog,which)->{ if (active && isAttachedToWindow()) IceContacts.call(c,contact); }));
    }
    private void showIceDialog(AlertDialog.Builder builder) {
        closeIceDialog();
        try { iceDialog=IceContacts.dialog(c,builder); }
        catch (WindowManager.BadTokenException | SecurityException e) {
            Toast.makeText(c,"ICE contacts could not open",Toast.LENGTH_SHORT).show();
        }
    }
    private Button button(String description) {
        Button b=new Button(c); b.setBackgroundColor(0x00000000); b.setPadding(0,0,0,0);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setContentDescription(description); b.setFocusable(true); b.setStateListAnimator(null);
        b.setOnFocusChangeListener((v,f)->invalidate());
        b.setOnTouchListener((v,e)->{ postInvalidateOnAnimation(); return false; });
        return b;
    }
    private String[] keyboardKeys() {
        String[] result=new String[KEYBOARD_COLUMNS*KEYBOARD_ROWS];
        java.util.Arrays.fill(result,"");
        String alphabet="1234567890qwertyuiopasdfghjklzxcvbnm";
        String punctuation="!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";
        String characters=symbols?punctuation:caps?alphabet.toUpperCase(java.util.Locale.ROOT):alphabet;
        for (int i=0;i<characters.length();i++) {
            int slot=!symbols && i>=29?i+1:i;
            result[slot]=String.valueOf(characters.charAt(i));
        }
        result[40]="⇧"; result[41]=symbols?"ABC":"#+=";
        result[44]=" "; result[48]="⌫"; result[49]="↵";
        return result;
    }

    private void geometry(int w,int h) {
        RectF next=new RectF(Math.min(w/4f,insets.left),Math.min(h/4f,insets.top),
            w-Math.min(w/4f,insets.right),h-Math.min(h/4f,insets.bottom));
        if (!safe.equals(next)) { corners.clear(); touches.clear(); cornerStream=false; }
        safe.set(next);
        content.set(safe);
        if (glass!=null) content.top=glass.layoutStatus(safe,topCutout,waterfallTop,density);
        boolean hasIce=getChildCount()>(pin?keys.length:1);
        float iceWidth=Math.min(safe.width()*.4f,88*density);
        float iceHeight=Math.min(safe.height()*.14f,44*density);
        float iceCenter=safe.centerX(),iceBottom=safe.bottom-8*density;
        if (glass!=null && !pin) {
            float side=Math.max(safe.left,w-safe.right);
            float bottom=h-Math.min(h/4f,visibleBottom);
            content.set(side,Math.min(content.top,bottom),w-side,bottom);
            glass.layoutFace(content,w,density);
            if (hasIce) {
                float gap=glass.footerTop()-glass.headerBottom();
                iceHeight=Math.min(iceHeight,gap*.65f);
                iceCenter=content.centerX();
                iceBottom=glass.footerTop()-Math.min(8*density,gap*.17f);
            }
        } else if (hasIce) {
            content.bottom=Math.max(content.top+1,iceBottom-iceHeight-4*density);
        }
        iceBounds.set(iceCenter-iceWidth/2,iceBottom-iceHeight,iceCenter+iceWidth/2,iceBottom);
        if (pin) layoutKeypad();
        else layoutSlider();
    }

    private void layoutSlider() {
        RectF old=new RectF(track);
        track.set(glass!=null?glass.track(content,density):design.get(TRACK).bounds(content,density));
        RectF inner=new RectF(track);
        float margin=Math.min(4*density,Math.min(track.width(),track.height())*.1f);
        inner.inset(margin,margin);
        if (glass==null) thumb.set(design.get(THUMB).bounds(inner,density));
        else thumb.set(glass.thumb(inner));
        float width=Math.min(thumb.width(),inner.width()*.45f); thumb.right=thumb.left+width;
        float span=inner.width()-width;
        float inset=glass==null?Math.min(.25f,design.get(THUMB).x/100)*span:0;
        float start=reverse?inner.right-width/2-inset:inner.left+width/2+inset;
        float end=reverse?inner.left+width/2:inner.right-width/2;
        float frac=glass==null?p.getFloat("threshold",66.6667f)/100:2f/3;
        float target=reverse?track.right-track.width()*frac:track.left+track.width()*frac;
        if (!old.equals(track) || slide.start!=start || slide.end!=end) slide.configure(start,end,target);
        thumb.offsetTo(slide.position-width/2,thumb.top);
    }

    private void layoutKeypad() {
        panel.set(glass!=null?glass.panel(content,density):design.get(PANEL).bounds(content,density));
        RectF grid=new RectF(panel);
        grid.inset(Math.min(10*density,panel.width()*.05f),Math.min(10*density,panel.height()*.04f));
        grid.top+=grid.height()*.20f;
        int columns=keys==KEYS?3:KEYBOARD_COLUMNS,rows=keys==KEYS?4:KEYBOARD_ROWS;
        float cw=grid.width()/columns,ch=grid.height()/rows;
        for (int i=0;i<keys.length;i++) {
            float left=grid.left+i%columns*cw,top=grid.top+i/columns*ch;
            cells[i].set(left,top,left+cw,top+ch);
        }
    }
    private RectF touchBounds(int i) { return i==(pin?keys.length:1)?iceBounds:pin?cells[i]:track; }
    @Override protected void onMeasure(int ws,int hs) {
        int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
        setMeasuredDimension(w,h); geometry(w,h);
        for (int i=0;i<getChildCount();i++) {
            RectF r=touchBounds(i);
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.max(1,Math.round(r.width())),MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1,Math.round(r.height())),MeasureSpec.EXACTLY));
        }
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b) {
        for (int i=0;i<getChildCount();i++) {
            RectF rc=touchBounds(i); View v=getChildAt(i);
            int x=Math.round(rc.left),y=Math.round(rc.top); v.layout(x,y,x+v.getMeasuredWidth(),y+v.getMeasuredHeight());
        }
    }
    private RectF box(Design.Part part,RectF parent) {
        RectF r=design.get(part).bounds(parent,density);
        if (reverse && (part==SLIDE_LABEL || part==TARGET)) r.offsetTo(parent.left+parent.right-r.right,r.top);
        return r;
    }
    private void focus(Canvas cv,RectF r,View v) {
        if (!v.isPressed() && (isInTouchMode() || !v.isFocused())) return;
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xbfe8f9df); paint.setStrokeWidth(2*density);
        RectF box=new RectF(r); box.inset(density,density); cv.drawRoundRect(box,10*density,10*density,paint);
    }
    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        if (glass!=null) {
            drawGlass(cv);
            return;
        }
        removeCallbacks(glassFrame);
        art.background(cv,getWidth(),getHeight(),pin);
        if (safe.isEmpty()) return;
        if (pin) {
            art.surface(cv,PANEL,panel);
            art.text(cv,PIN_STATUS,box(PIN_STATUS,panel),prompt());
            for (int i=0;i<keys.length;i++) {
                if (keys[i].isEmpty()) continue;
                Design.Look surface=keys==KEYS?design.keys[i]:design.get(KEY);
                Design.Look label=keys==KEYS?design.keyLabels[i]:design.get(KEY_LABEL);
                RectF key=surface.bounds(cells[i],density);
                art.surface(cv,surface,key); focus(cv,key,getChildAt(i));
                art.text(cv,label,label.bounds(key,density),displayKey(keys[i]));
            }
            return;
        }
        ZonedDateTime now=ZonedDateTime.now();
        if (analogMode) analog.draw(cv,box(ANALOG,safe),now,density);
        else if (classicFlip!=null) drawClassicFlip(cv,clock.format(now));
        else art.text(cv,CLOCK,box(CLOCK,safe),clock.format(now));
        classicData(cv,DATE,date.format(now));
        Weather.Reading reading=weatherReading();
        String weather=weatherLabel(reading);
        art.glyph(cv,WEATHER_ICON,box(WEATHER_ICON,safe),FaceArt.weatherIcon(reading==null?-1:reading.code),reading==null||reading.day,false);
        classicData(cv,WEATHER,weather);
        classicData(cv,SMS,counter("sms.label","Unread SMS  ·  {count}",preview?2:data.sms));
        classicData(cv,NOTICES,counter("notice.label","Notifications  ·  {count}",preview?5:NoticeService.count));
        classicData(cv,OWNER,ownerMessage);
        art.surface(cv,TRACK,track);
        art.text(cv,SLIDE_LABEL,box(SLIDE_LABEL,track),p.getString("slide.label","Slide to unlock"));
        art.glyph(cv,TARGET,box(TARGET,track),"arrows",true,reverse);
        thumb.offsetTo(slide.position-thumb.width()/2,thumb.top);
        art.surface(cv,THUMB,thumb);
        art.glyph(cv,HANDLE_ICON,box(HANDLE_ICON,thumb),"lock",true,false);
        focus(cv,thumb,getChildAt(0));
    }
    private long animationTime() {
        return active && !leaving && isShown() && ValueAnimator.areAnimatorsEnabled()?SystemClock.uptimeMillis():0;
    }

    private void drawClassicFlip(Canvas canvas,String time) {
        Design.Look clockLook=design.get(CLOCK);
        if (!clockLook.visible) return;
        RectF bounds=box(CLOCK,safe);
        float height=Math.min(bounds.height()*.90f,clockLook.size*density*1.05f);
        if (classicFlip.draw(canvas,time,bounds.centerX(),bounds.centerY(),height,bounds.width(),
            art.font(clockLook),clockLook.align,animationTime())) postDelayed(glassFrame,32);
    }

    private void classicData(Canvas canvas,Design.Part part,String value) {
        Design.Look look=design.get(part);
        if (!look.visible || value.isEmpty()) return;
        RectF bounds=box(part,safe);
        String key=part.name()+".";
        if (p.getBoolean(key+"frame",true)) {
            Design.Look trackLook=design.get(TRACK);
            int fill=Design.color(p.getString(key+"frameFill",Design.hex(GlassOptions.opacity(trackLook.fill,215))));
            int edge=Design.color(p.getString(key+"frameEdge",Design.hex(trackLook.edge)));
            art.frame(canvas,bounds,fill,edge,p.getFloat(key+"frameRadius",12),p.getFloat(key+"frameLine",1.5f));
        }
        if (part==OWNER) art.message(canvas,bounds,value,ownerScroll);
        else art.text(canvas,look,bounds,value);
    }

    private Weather.Reading weatherReading() {
        return preview?new Weather.Reading(18,2,true,System.currentTimeMillis()):data.weather;
    }

    private String weatherLabel(Weather.Reading reading) {
        return reading==null?data.weatherState:reading.label(p.getBoolean("fahrenheit",false),System.currentTimeMillis());
    }

    private void drawGlass(Canvas canvas) {
        removeCallbacks(glassFrame);
        glass.background(canvas,art.assets,design.fit,getWidth(),getHeight(),pin);
        if (safe.isEmpty()) return;
        int ice=pin?keys.length:1;
        if (pin) {
            int pressed=-1;
            for (int i=0;i<keys.length;i++) if (getChildAt(i).isPressed()) pressed=i;
            glass.keypad(canvas,panel,cells,prompt(),keys,pressed,density);
            if (!isInTouchMode()) for (int i=0;i<keys.length;i++) focus(canvas,cells[i],getChildAt(i));
        } else {
            ZonedDateTime now=ZonedDateTime.now();
            thumb.offsetTo(slide.position-thumb.width()/2,thumb.top);
            float powerBottom=getChildCount()>ice?iceBounds.top-4*density:glass.footerTop();
            long frameTime=animationTime();
            boolean showWeather=p.getBoolean(GlassOptions.WEATHER_VISIBLE,false);
            Weather.Reading reading=showWeather?weatherReading():null;
            int delay=glass.face(canvas,content,track,thumb,clock.format(now),date.format(now),battery,
                density,slide.dragging,powerBottom,art.assets,frameTime,
                showWeather?weatherLabel(reading):null,reading);
            if (delay>0) postDelayed(glassFrame,delay);
            if (!isInTouchMode()) focus(canvas,thumb,getChildAt(0));
        }
        glass.status(canvas,getWidth(),preview?5:NoticeService.count,battery);
        if (getChildCount()>ice) {
            View button=getChildAt(ice);
            glass.ice(canvas,iceBounds,button.isPressed(),density);
            if (!isInTouchMode()) focus(canvas,iceBounds,button);
        }
    }

    private String counter(String key,String fallback,int n) {
        return p.getString(key,fallback).replace("{count}",n<0?"—":Integer.toString(n));
    }
    private String prompt() {
        if (busy) return "Checking…";
        long wait=preview?0:Pin.remaining(c);
        if (wait>0) return "Try again in "+wait+"s";
        if (SystemClock.uptimeMillis()<messageUntil && !message.isEmpty()) return message;
        if (digits.length()==0) return entryLabel();
        char[] mask=new char[digits.length()];
        java.util.Arrays.fill(mask,'●');
        return new String(mask);
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        if (glass!=null || pin || !design.get(OWNER).visible || art.messageOverflow()<=0) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!box(OWNER,safe).contains(event.getX(),event.getY())) return false;
                ownerTouchY=event.getY(); return true;
            case MotionEvent.ACTION_MOVE:
                ownerScroll=Mechanics.clamp(ownerScroll+ownerTouchY-event.getY(),0,art.messageOverflow());
                ownerTouchY=event.getY(); invalidate(); return true;
            default: return true;
        }
    }
    private boolean drag(View v,MotionEvent e) {
        float x=e.getX()+v.getLeft(),y=e.getY()+v.getTop();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (leaving || !active) return true;
                if (returning!=null) returning.cancel();
                thumb.offsetTo(slide.position-thumb.width()/2,thumb.top);
                RectF hit=new RectF(thumb);
                hit.inset(-Math.max(2*density,(48*density-hit.width())/2),-Math.max(2*density,(48*density-hit.height())/2));
                if (hit.contains(x,y)) { owner=e.getPointerId(0); slide.grab(x); haptic(HapticFeedbackConstants.VIRTUAL_KEY); }
                else snap();
                return true;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                if (owner<0 || e.getPointerId(0)!=owner || !slide.dragging) return true;
                if (y<track.top-32*density || y>track.bottom+32*density) { snap(); return true; }
                if (slide.move(x)) { owner=-1; trigger(); }
                else if (e.getActionMasked()==MotionEvent.ACTION_UP) snap();
                invalidate(); return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL: snap(); return true;
            default: return true;
        }
    }
    private void snap() {
        owner=-1; slide.dragging=false;
        if (returning!=null) returning.cancel();
        returning=ValueAnimator.ofFloat(slide.position,slide.start); returning.setDuration(175);
        returning.addUpdateListener(a->{ slide.position=(Float)a.getAnimatedValue(); invalidate(); }); returning.start();
    }
    private void haptic(int kind) { if (glass!=null || p.getBoolean("haptic",true)) performHapticFeedback(kind); }
    private void trigger() {
        if (pin || leaving || !active) return;
        haptic(android.os.Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.VIRTUAL_KEY);
        if (!Pin.set(c)) { leaving=true; exit.close(false); return; }
        pin=true; corners.clear(); touches.clear(); clearEntry();
        controls(); cadence(); announceForAccessibility(entryLabel());
    }
    static String displayKey(String key) { return key.equals(" ")?"␣":key; }

    private String entryLabel() {
        if (Pin.usesKeyboard(c)) return "Enter passcode";
        return glass!=null?"Enter PIN":p.getString("pin.label","Enter PIN");
    }

    private void clearEntry() {
        for (int i=0;i<digits.length();i++) digits.setCharAt(i,'\0');
        digits.setLength(0);
    }

    private void press(String key) {
        if (!active || leaving || busy || (!preview && Pin.remaining(c)>0)) return;
        haptic(HapticFeedbackConstants.VIRTUAL_KEY); message="";
        if (key.equals("⇧") || key.equals("#+=") || key.equals("ABC")) {
            if (key.equals("⇧")) { caps=!caps; symbols=false; }
            else symbols=key.equals("#+=");
            controls();
            return;
        }
        if (key.equals("⌫")) {
            int last=digits.length()-1;
            if (last>=0) { digits.setCharAt(last,'\0'); digits.setLength(last); }
        }
        else if (key.equals("↵")) {
            if (preview) { leaving=true; exit.close(false); return; }
            if (digits.length()<4) { status("Enter at least 4 characters"); return; }
            int ticket=++verification;
            char[] entered=new char[digits.length()]; digits.getChars(0,digits.length(),entered,0);
            clearEntry(); busy=true;
            Jobs.pins.execute(()->{
                boolean ok=Pin.matches(c,entered);
                Jobs.main.post(()->{
                    if (ticket!=verification || !isAttachedToWindow() || leaving || !Store.locked(c)) return;
                    busy=false; Pin.attempt(c,ok);
                    if (ok) { leaving=true; exit.close(false); } else status("Incorrect passcode");
                });
            });
        } else if (key.length()==1 && digits.length()<Pin.MAX_LENGTH) digits.append(key);
        invalidate();
    }
    private void status(String text) {
        message=text; messageUntil=SystemClock.uptimeMillis()+1700; announceForAccessibility(text); invalidate();
    }
    private int corner(float x,float y) {
        return Mechanics.Corners.hit(x,y,safe.left,safe.top,safe.right,safe.bottom,density);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (!pin || preview || !active || leaving) return super.dispatchTouchEvent(e);
        int action=e.getActionMasked(),idx=e.getActionIndex(),id=e.getPointerId(idx);
        float x=e.getX(idx),y=e.getY(idx);
        if (action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN) {
            if (action==MotionEvent.ACTION_DOWN) { touches.clear(); cornerStream=corner(x,y)>=0; }
            if (corner(x,y)<0) { corners.clear(); touches.clear(); }
            else if (cornerStream) touches.put(id,new PointF(x,y));
        } else if (action==MotionEvent.ACTION_MOVE && cornerStream) {
            float slop=ViewConfiguration.get(c).getScaledTouchSlop()*2f;
            for (int i=0;i<e.getPointerCount();i++) {
                int key=e.getPointerId(i); PointF a=touches.get(key);
                if (a!=null && Math.hypot(e.getX(i)-a.x,e.getY(i)-a.y)>slop) touches.remove(key);
            }
        } else if (action==MotionEvent.ACTION_CANCEL) { corners.clear(); touches.clear(); }
        else if (action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_POINTER_UP) {
            PointF a=touches.get(id); touches.remove(id); int k=corner(x,y);
            if (a!=null && k>=0 && k==corner(a.x,a.y) && corners.tap(k,e.getEventTime())) {
                verification++; clearEntry(); leaving=true; exit.close(true); return true;
            }
        }
        boolean consume=cornerStream;
        if (action==MotionEvent.ACTION_CANCEL || action==MotionEvent.ACTION_UP) cornerStream=false;
        return consume || super.dispatchTouchEvent(e);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (pin) info.setContentDescription(prompt());
        else if (glass!=null) {
            ZonedDateTime now=ZonedDateTime.now();
            String summary=clock.format(now)+". "+date.format(now);
            if (glass.showsPower(battery)) summary+=". Battery "+battery.percent+"%. "+battery.status();
            int unread=preview?5:NoticeService.count;
            if (glass.showsStatus() && unread>0) summary+=". "+unread+(unread==1?" notification":" notifications");
            info.setContentDescription(summary);
        } else {
            ZonedDateTime now=ZonedDateTime.now();
            StringBuilder summary=new StringBuilder();
            if (design.get(analogMode?ANALOG:CLOCK).visible) summary.append(clock.format(now)).append(". ");
            if (design.get(DATE).visible) summary.append(date.format(now)).append(". ");
            if (design.get(WEATHER).visible && data.weather!=null) summary.append(data.weather.label(p.getBoolean("fahrenheit",false),System.currentTimeMillis())).append(". ");
            if (design.get(SMS).visible) summary.append(counter("sms.label","Unread SMS {count}",preview?2:data.sms)).append(". ");
            if (design.get(NOTICES).visible) summary.append(counter("notice.label","Notifications {count}",preview?5:NoticeService.count));
            if (design.get(OWNER).visible && !ownerMessage.isEmpty()) summary.append(". ").append(ownerMessage);
            info.setContentDescription(summary);
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (!preview && e.getKeyCode()==KeyEvent.KEYCODE_BACK) return true;
        if (pin && e.getAction()==KeyEvent.ACTION_UP && e.getRepeatCount()==0) {
            char ch=(char)e.getUnicodeChar();
            if (keys==KEYS?ch>='0' && ch<='9':ch>=32 && ch<=126) { press(Character.toString(ch)); return true; }
            if (e.getKeyCode()==KeyEvent.KEYCODE_DEL) { press("⌫"); return true; }
            if (e.getKeyCode()==KeyEvent.KEYCODE_ENTER && !hasFocus()) { press("↵"); return true; }
        }
        return super.dispatchKeyEvent(e);
    }
}
