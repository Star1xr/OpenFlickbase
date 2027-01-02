package com.brouken.player;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.Random;

/** A card breaks into small, independently moving fragments instead of fading as a whole. */
final class FilmDust extends View {
    private final Bitmap snapshot;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    private final ArrayList<Particle> particles=new ArrayList<>();
    private final int cardW,cardH,margin;
    private float time;
    private static final class Particle {
        int x,y,w,h;float delay,dx,dy,turn,scale;
    }
    private FilmDust(Context context,Bitmap source,int w,int h,int pad) {
        super(context);
        snapshot=source;cardW=w;cardH=h;margin=pad;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        Random random=new Random();
        int step=Math.max(3,(int)Math.ceil(Math.sqrt((double)source.getWidth()*source.getHeight()/1700)));
        for(int y=0;y<source.getHeight();y+=step) for(int x=0;x<source.getWidth();x+=step) {
            Particle p=new Particle();p.x=x;p.y=y;p.w=Math.min(step,source.getWidth()-x);p.h=Math.min(step,source.getHeight()-y);
            p.delay=.35f*(1-x/(float)source.getWidth())+.16f*random.nextFloat();
            p.dx=pad*(.3f+random.nextFloat()*.9f);p.dy=-pad*(.25f+random.nextFloat()*.75f);
            p.turn=(random.nextFloat()-.5f)*240;p.scale=.15f+random.nextFloat()*.4f;
            particles.add(p);
        }
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx=cardW/(float)snapshot.getWidth(),sy=cardH/(float)snapshot.getHeight();
        for(Particle p:particles) {
            float t=Math.max(0,Math.min(1,(time-p.delay)/(1-p.delay)));
            if(t>=1)continue;
            float drift=t*t,scale=1-(1-p.scale)*t;
            float x=margin+p.x*sx+p.dx*drift,y=margin+p.y*sy+p.dy*drift;
            float w=p.w*sx,h=p.h*sy;
            src.set(p.x,p.y,p.x+p.w,p.y+p.h);
            dst.set(x,y,x+w*scale,y+h*scale);
            paint.setAlpha((int)(255*(1-t*t)));
            if(t>0){canvas.save();canvas.rotate(p.turn*t,x+w*.5f,y+h*.5f);}
            canvas.drawBitmap(snapshot,src,dst,paint);
            if(t>0)canvas.restore();
        }
    }
    static boolean animate(FrameLayout host,View card,Runnable done) {
        int w=card.getWidth(),h=card.getHeight();
        if(w<=0||h<=0||!card.isShown())return false;
        int pad=Math.round(100*host.getResources().getDisplayMetrics().density);
        float ratio=Math.min(1f,420f/Math.max(w,h));
        Bitmap bitmap;
        try {
            bitmap=Bitmap.createBitmap(Math.max(1,Math.round(w*ratio)),Math.max(1,Math.round(h*ratio)),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bitmap);canvas.scale(ratio,ratio);card.draw(canvas);
        }catch(RuntimeException|OutOfMemoryError error){return false;}
        int[] hostAt=new int[2],cardAt=new int[2];host.getLocationInWindow(hostAt);card.getLocationInWindow(cardAt);
        FilmDust dust=new FilmDust(host.getContext(),bitmap,w,h,pad);
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(w+2*pad,h+2*pad);
        params.leftMargin=cardAt[0]-hostAt[0]-pad;params.topMargin=cardAt[1]-hostAt[1]-pad;
        host.addView(dust,params);card.setAlpha(0f);card.setClickable(false);
        ValueAnimator animation=ValueAnimator.ofFloat(0f,1f);animation.setDuration(840);
        animation.setInterpolator(new android.view.animation.LinearInterpolator());
        animation.addUpdateListener(a->{dust.time=(Float)a.getAnimatedValue();dust.invalidate();});
        animation.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator a){
                if(dust.getParent() instanceof ViewGroup)((ViewGroup)dust.getParent()).removeView(dust);
                bitmap.recycle();done.run();
            }
        });
        animation.start();return true;
    }
}
