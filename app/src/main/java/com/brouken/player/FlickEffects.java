package com.brouken.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.animation.ValueAnimator;
import android.view.View;
import java.util.Random;

/** Small original Canvas effects. Nothing is drawn over a playing film. */
final class FlickEffects extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Random random=new Random(471);
    private final float[] x=new float[36],y=new float[36],phase=new float[36],speed=new float[36];
    private int effect;
    private long start=SystemClock.uptimeMillis();
    FlickEffects(Context c,int effect){super(c);this.effect=effect;setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for(int i=0;i<x.length;i++){x[i]=random.nextFloat();y[i]=random.nextFloat();phase[i]=random.nextFloat()*6.28f;speed[i]=.3f+random.nextFloat()*.6f;}}
    void setEffect(int value){effect=value;start=SystemClock.uptimeMillis();invalidate();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(effect==0 || (android.os.Build.VERSION.SDK_INT>=26 && !ValueAnimator.areAnimatorsEnabled()) || getWindowVisibility()!=VISIBLE)return;
        float w=getWidth(),h=getHeight(),t=(SystemClock.uptimeMillis()-start)/1000f,d=getResources().getDisplayMetrics().density;
        if(w<=0||h<=0)return;
        if(effect==3||effect==4){
            for(int j=0;j<3;j++){float age=(t*.4f+j*.31f)%1f;float cx=w*(.22f+j*.27f),cy=h*(.18f+(j%2)*.19f);
                int col=effect==4?(j%2==0?0xffffbb55:0xffe65b5b):new int[]{0xff89b9fd,0xfff4cf73,0xffeaa4d0}[j];
                paint.setColor(col);paint.setAlpha((int)(75*(1-age)));paint.setStrokeWidth(d*1.3f);
                for(int k=0;k<20;k++){double a=k*Math.PI/10+j;float r=age*Math.min(w,h)*.24f;
                    float px=cx+(float)Math.cos(a)*r,py=cy+(float)Math.sin(a)*r;
                    c.drawCircle(px,py,d*1.8f,paint);}
            }
        }else{
            for(int i=0;i<x.length;i++){
                if(effect>=5&&i>=20)break;
                float px=((x[i]+.025f*(float)Math.sin(t*.7f+phase[i])+1)%1)*w;
                float py;
                if(effect==1||effect==2)py=((y[i]+t*(effect==1?.24f:.035f)*speed[i])%1)*h;
                else py=((y[i]-t*.025f*speed[i]+1000)%1)*h;
                if(effect==1){paint.setColor(0xff82b9df);paint.setAlpha(45);paint.setStrokeWidth(d);c.drawLine(px,py,px-d*4,py+d*14,paint);}
                else if(effect==2){paint.setColor(0xffdceefc);paint.setAlpha(85);c.drawCircle(px,py,d*(1+speed[i]*1.5f),paint);}
                else if(effect==5){paint.setColor(0xfffce98a);paint.setAlpha((int)(26+69*(.5+.5*Math.sin(t*1.1+phase[i]))));c.drawCircle(px,py,d*2.2f,paint);}
                else if(effect==6){paint.setColor(0xff9888bd);paint.setAlpha(80);float wing=d*(3+2*(float)Math.sin(t*5+phase[i]));path.reset();path.moveTo(px,py);path.lineTo(px-8*d,py-wing);path.lineTo(px-4*d,py+2*d);path.lineTo(px,py+d);path.lineTo(px+4*d,py+2*d);path.lineTo(px+8*d,py-wing);path.close();c.drawPath(path,paint);}
                else if(effect==7){paint.setColor(0xffe88eaf);paint.setAlpha(70);float a=d*4;path.reset();path.moveTo(px,py+a);path.cubicTo(px-a*2,py-a,px-a,py-a*2,px,py-a*.5f);path.cubicTo(px+a,py-a*2,px+a*2,py-a,px,py+a);path.close();c.drawPath(path,paint);}
            }
        }
        postInvalidateDelayed(33);
    }
    @Override protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);if(v==VISIBLE)invalidate();}
}
