package com.brouken.player;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

/** Two Material-style fast-forward arrows with a traveling pulse while speed is held. */
final class SpeedChevrons extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow=new Path();
    private ValueAnimator animator;
    private float phase;
    SpeedChevrons(){paint.setColor(Color.WHITE);}
    @Override public void draw(Canvas canvas){
        Rect b=getBounds();
        float scale=Math.min(b.width()/28f,b.height()/24f);
        canvas.save();canvas.translate(b.left+(b.width()-28*scale)/2,b.top+(b.height()-24*scale)/2);canvas.scale(scale,scale);
        for(int i=0;i<2;i++){
            float t=(phase-i*.25f+1)%1f;
            float wave=(float)(.5-.5*Math.cos(2*Math.PI*t));
            float x=2+i*12+wave*1.8f;
            paint.setAlpha((int)(100+155*wave));
            arrow.reset();arrow.moveTo(x,5);arrow.lineTo(x+10,12);arrow.lineTo(x,19);arrow.close();
            canvas.drawPath(arrow,paint);
        }
        canvas.restore();
    }
    void start(){
        stop();
        animator=ValueAnimator.ofFloat(0f,1f);animator.setDuration(740);
        animator.setRepeatCount(ValueAnimator.INFINITE);animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a->{phase=(Float)a.getAnimatedValue();invalidateSelf();});
        animator.start();
    }
    void stop(){if(animator!=null){animator.cancel();animator=null;}}
    @Override public void setAlpha(int value){paint.setAlpha(value);}
    @Override public void setColorFilter(ColorFilter value){paint.setColorFilter(value);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
