package com.zoeykl.simplelock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

final class CallPad extends ViewGroup {
    private static final String[] KEYS={"1","2","3","4","5","6","7","8","9","*","0","#"};
    private final RectF panel=new RectF();
    private final RectF[] cells=new RectF[KEYS.length];
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Design design;
    private final FaceArt art;
    private final GlassStyle glass;
    private final Call call;
    private final float density;
    private final Runnable stop=this::stopTone;
    private boolean sounding;

    CallPad(Context context,Call call) {
        super(context);
        this.call=call;
        density=getResources().getDisplayMetrics().density;
        design=new Design(context);
        art=new FaceArt(context,design);
        glass=design.glass?new GlassStyle(new GlassOptions(Store.of(context))):null;
        setWillNotDraw(false);
        for (int i=0;i<KEYS.length;i++) {
            String key=KEYS[i];
            cells[i]=new RectF();
            Button button=new Button(context);
            button.setBackgroundColor(Color.TRANSPARENT);
            button.setContentDescription(key);
            button.setOnClickListener(v->send(key.charAt(0)));
            button.setOnFocusChangeListener((v,focused)->invalidate());
            button.setOnTouchListener((v,event)->{ postInvalidateOnAnimation(); return false; });
            addView(button);
        }
        Jobs.data.execute(()->{
            Assets assets=Assets.load(context,design);
            post(()->{ art.assets=assets; invalidate(); });
        });
    }

    private void send(char digit) {
        if (call==null || call.getState()!=Call.STATE_ACTIVE) return;
        main.removeCallbacks(stop);
        stopTone();
        try {
            call.playDtmfTone(digit);
            sounding=true;
            main.postDelayed(stop,160);
        } catch (RuntimeException ignored) { }
    }

    private void stopTone() {
        if (!sounding) return;
        sounding=false;
        try { call.stopDtmfTone(); } catch (RuntimeException ignored) { }
    }

    @Override protected void onDetachedFromWindow() {
        main.removeCallbacks(stop);
        stopTone();
        super.onDetachedFromWindow();
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec) {
        int width=MeasureSpec.getSize(widthSpec);
        int height=resolveSize(Math.round(Math.min(420*density,getResources().getDisplayMetrics().heightPixels*.57f)),heightSpec);
        setMeasuredDimension(width,height);
        RectF bounds=new RectF(0,0,width,height);
        panel.set(glass==null?design.get(Design.Part.PANEL).bounds(bounds,density):glass.panel(bounds,density));
        float inset=Math.min(8*density,panel.width()*.045f);
        float stepX=(panel.width()-2*inset)/3,stepY=panel.height()*.78f/4;
        float top=panel.top+panel.height()*.20f;
        for (int i=0;i<cells.length;i++) {
            float x=panel.left+inset+(i%3)*stepX, y=top+(i/3)*stepY;
            cells[i].set(x,y,x+stepX,y+stepY);
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.round(stepX),MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.round(stepY),MeasureSpec.EXACTLY));
        }
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom) {
        for (int i=0;i<cells.length;i++) {
            RectF cell=cells[i];
            getChildAt(i).layout(Math.round(cell.left),Math.round(cell.top),Math.round(cell.right),Math.round(cell.bottom));
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        if (glass!=null) {
            int pressed=-1;
            for (int i=0;i<cells.length;i++) if (getChildAt(i).isPressed()) pressed=i;
            glass.background(canvas,art.assets,design.fit,getWidth(),getHeight(),true);
            glass.keypad(canvas,panel,cells,"In-call keypad",KEYS,pressed,density);
            return;
        }
        art.background(canvas,getWidth(),getHeight(),true);
        art.surface(canvas,Design.Part.PANEL,panel);
        art.text(canvas,Design.Part.PIN_STATUS,design.get(Design.Part.PIN_STATUS).bounds(panel,density),"In-call keypad");
        for (int i=0;i<cells.length;i++) {
            RectF key=design.keys[i].bounds(cells[i],density);
            art.surface(canvas,design.keys[i],key);
            art.text(canvas,design.keyLabels[i],design.keyLabels[i].bounds(key,density),KEYS[i]);
        }
    }
}
