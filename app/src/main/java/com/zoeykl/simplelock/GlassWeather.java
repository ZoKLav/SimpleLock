package com.zoeykl.simplelock;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

final class GlassWeather {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape=new Path();

    void draw(Canvas canvas,float x,float y,float size,String condition,boolean day) {
        if (size<1) return;
        int saved=canvas.save();
        canvas.translate(x,y);
        canvas.scale(size/48,size/48);
        boolean clear=condition.equals("clear");
        if (clear || condition.equals("partly")) drawSky(canvas,clear?24:32,clear?23:14,day);
        if (!clear) drawCloud(canvas,condition);
        canvas.restoreToCount(saved);
    }

    private void drawSky(Canvas canvas,float x,float y,boolean day) {
        if (day) {
            color(0xFFF5AF33);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(2.2f);
            for (int i=0;i<8;i++) {
                double a=i*Math.PI/4;
                float u=(float)Math.cos(a),v=(float)Math.sin(a);
                canvas.drawLine(x+u*12,y+v*12,x+u*15,y+v*15,paint);
            }
            paint.setShader(new RadialGradient(x-3,y-4,15,
                new int[]{0xFFFFFFCF,0xFFFFD45D,0xFFD8781C},null,Shader.TileMode.CLAMP));
            canvas.drawCircle(x,y,10,paint);
        } else {
            shape.reset();
            shape.moveTo(x+4,y-11);
            shape.cubicTo(x-16,y-14,x-14,y+16,x+9,y+7);
            shape.cubicTo(x-1,y+6,x-5,y-4,x+4,y-11);
            shape.close();
            gradient(y-12,y+11,0xFFFAFCFF,0xFF739FCE);
            canvas.drawPath(shape,paint);
        }
    }

    private void drawCloud(Canvas canvas,String condition) {
        boolean storm=condition.equals("storm");
        shape.reset();
        shape.moveTo(11,32);
        shape.cubicTo(0,32,1,19,11,19);
        shape.cubicTo(13,7,31,5,35,19);
        shape.cubicTo(49,16,50,32,38,32);
        shape.close();
        color(0x6607182D);
        int saved=canvas.save();
        canvas.translate(0,1.5f);
        canvas.drawPath(shape,paint);
        canvas.restoreToCount(saved);
        gradient(8,33,storm?0xFFA6B9CB:0xFFF8FCFF,storm?0xFF3D5279:0xFF6B9DBF);
        canvas.drawPath(shape,paint);
        gradient(12,24,0xCCFFFFFF,0x06FFFFFF);
        canvas.drawOval(13,12,31,22,paint);
        if (storm) {
            shape.reset();
            shape.moveTo(24,28); shape.lineTo(17,39); shape.lineTo(23,39);
            shape.lineTo(20,47); shape.lineTo(33,35); shape.lineTo(27,35); shape.lineTo(30,28);
            shape.close();
            gradient(28,47,0xFFFFFCC1,0xFFE39524);
            canvas.drawPath(shape,paint);
        } else if (condition.equals("fog")) {
            gradient(35,46,0xFFDBEDF8,0xFF7397BB);
            canvas.drawRoundRect(8,36,40,39,1.5f,1.5f,paint);
            canvas.drawRoundRect(13,42,35,45,1.5f,1.5f,paint);
        } else if (condition.equals("snow") || condition.equals("sleet")) {
            gradient(34,47,0xFFF7FFFF,0xFF8AC9EC);
            for (int i=0;i<3;i++) canvas.drawCircle(14+10*i,39+i%2*4,2.6f,paint);
        } else if (condition.equals("rain") || condition.equals("drizzle")) {
            gradient(33,47,0xFFD6F7FF,0xFF188BD9);
            paint.setStrokeWidth(condition.equals("drizzle")?1.6f:2.8f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int i=0;i<3;i++) canvas.drawLine(15+10*i,36,11+10*i,condition.equals("drizzle")?40:45,paint);
        }
    }

    private void color(int color) {
        paint.setShader(null);
        paint.setColor(color);
    }

    private void gradient(float top,float bottom,int light,int dark) {
        color(0xFFFFFFFF);
        paint.setShader(new LinearGradient(0,top,0,bottom,light,dark,Shader.TileMode.CLAMP));
    }
}
