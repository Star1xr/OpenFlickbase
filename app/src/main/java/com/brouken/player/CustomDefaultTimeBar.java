package com.brouken.player;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.annotation.Nullable;
import androidx.media3.ui.DefaultTimeBar;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

class CustomDefaultTimeBar extends DefaultTimeBar {

    Rect scrubberBar;
    private boolean scrubbing;
    private int scrubbingStartX;
    private Rect progressBar, bufferedBar;
    private boolean separatedTrack;
    private long mediaDuration;
    private final Paint trackPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int trackPlayed=0xffC5D6FF, trackBuffered=0x99B5BBC1, trackUnplayed=0x88939DAA;

    public CustomDefaultTimeBar(Context context) {
        this(context, null);
    }

    public CustomDefaultTimeBar(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CustomDefaultTimeBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, attrs);
    }

    public CustomDefaultTimeBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr, @Nullable AttributeSet timebarAttrs) {
        this(context, attrs, defStyleAttr, timebarAttrs, 0);
    }

    public CustomDefaultTimeBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr, @Nullable AttributeSet timebarAttrs, int defStyleRes) {
        super(context, attrs, defStyleAttr, timebarAttrs, defStyleRes);
        try {
            scrubberBar=rect("scrubberBar");
            progressBar=rect("progressBar");
            bufferedBar=rect("bufferedBar");
            separatedTrack=scrubberBar!=null&&progressBar!=null&&bufferedBar!=null;
            if(separatedTrack){
                // Preserve the native scrubber, accessibility, position and touch handling.
                // Only replace the paint of the three horizontal track segments.
                super.setPlayedColor(Color.TRANSPARENT);
                super.setBufferedColor(Color.TRANSPARENT);
                super.setUnplayedColor(Color.TRANSPARENT);
            }
        } catch (NoSuchFieldException | IllegalAccessException e) {
            e.printStackTrace();
        }
    }

    private Rect rect(String name)throws NoSuchFieldException,IllegalAccessException{
        Field field=DefaultTimeBar.class.getDeclaredField(name);
        field.setAccessible(true);return (Rect)field.get(this);
    }
    @Override public void setDuration(long duration){super.setDuration(duration);mediaDuration=duration;}
    @Override public void setBufferedColor(int color){trackBuffered=color;super.setBufferedColor(separatedTrack?Color.TRANSPARENT:color);}
    @Override public void setPlayedColor(int color){trackPlayed=color;super.setPlayedColor(separatedTrack?Color.TRANSPARENT:color);}
    @Override public void setUnplayedColor(int color){trackUnplayed=color;super.setUnplayedColor(separatedTrack?Color.TRANSPARENT:color);}
    @Override public void onDraw(Canvas canvas){
        if(separatedTrack&&progressBar.width()>0){
            float left=progressBar.left,right=progressBar.right;
            float y=progressBar.centerY(),half=Math.min(progressBar.height()/2f,Utils.dpToPx(3));
            float gap=Utils.dpToPx(7);
            float handle=Math.max(left,Math.min(right,scrubberBar.right));
            float buffered=Math.max(handle,Math.min(right,bufferedBar.right));
            if(mediaDuration<=0)segment(canvas,left,right,y,half,trackUnplayed);
            else {
                segment(canvas,left,handle-gap,y,half,trackPlayed);
                float after=Math.min(right,handle+gap);
                segment(canvas,after,buffered,y,half,trackBuffered);
                segment(canvas,Math.max(after,buffered),right,y,half,trackUnplayed);
            }
        }
        super.onDraw(canvas);
    }
    private void segment(Canvas c,float left,float right,float y,float half,int color){
        if(right<=left||half<=0)return;trackPaint.setColor(color);
        c.drawRoundRect(left,y-half,right,y+half,half,half,trackPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && scrubberBar != null) {
            scrubbing = false;
            scrubbingStartX = (int)event.getX();
            final int distanceFromScrubber = Math.abs(scrubberBar.right - scrubbingStartX);
            if (distanceFromScrubber > Utils.dpToPx(24))
                return true;
            else
                scrubbing = true;
        }
        if (!scrubbing && event.getAction() == MotionEvent.ACTION_MOVE && scrubberBar != null) {
            final int distanceFromStart = Math.abs(((int)event.getX()) - scrubbingStartX);
            if (distanceFromStart > Utils.dpToPx(6)) {
                scrubbing = true;
                try {
                    final Method method = DefaultTimeBar.class.getDeclaredMethod("startScrubbing", long.class);
                    method.setAccessible(true);
                    method.invoke(this, (long) 0);
                } catch (NoSuchMethodException | SecurityException | IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
                    e.printStackTrace();
                }
            } else {
                return true;
            }
        }
        return super.onTouchEvent(event);
    }
}
