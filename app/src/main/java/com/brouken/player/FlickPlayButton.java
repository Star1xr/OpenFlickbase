package com.brouken.player;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;

/** Media3 supplies the authoritative state and accessibility description. */
public final class FlickPlayButton extends ImageButton {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private ValueAnimator morph;
    private float progress;
    private boolean targetPause, initialized;
    private static final float[] PLAY_L={7,5,12,8.5f,12,15.5f,7,19};
    private static final float[] PLAY_R={12,8.5f,19,12,19,12,12,15.5f};
    private static final float[] PAUSE_L={7,5,10,5,10,19,7,19};
    private static final float[] PAUSE_R={14,5,17,5,17,19,14,19};
    public FlickPlayButton(Context c,AttributeSet attrs){super(c,attrs);paint.setColor(0xff172238);}
    @Override public void setContentDescription(CharSequence description){
        super.setContentDescription(description);
        if(paint==null)return;
        boolean pause=getResources().getString(androidx.media3.ui.R.string.exo_controls_pause_description).contentEquals(description==null?"":description);
        if(!initialized){initialized=true;targetPause=pause;progress=pause?1:0;invalidate();return;}
        if(targetPause==pause)return;
        targetPause=pause;if(morph!=null)morph.cancel();
        float end=pause?1:0;
        if(!isShown()||(android.os.Build.VERSION.SDK_INT>=26&&!ValueAnimator.areAnimatorsEnabled())){progress=end;invalidate();return;}
        morph=ValueAnimator.ofFloat(progress,end);morph.setDuration(180);
        morph.setInterpolator(new DecelerateInterpolator());
        morph.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});morph.start();
    }
    @Override protected void onDraw(Canvas canvas){
        float size=Math.min(getWidth(),getHeight())*.62f;
        canvas.save();canvas.translate((getWidth()-size)/2,(getHeight()-size)/2);canvas.scale(size/24,size/24);
        polygon(canvas,PLAY_L,PAUSE_L);polygon(canvas,PLAY_R,PAUSE_R);canvas.restore();
    }
    private void polygon(Canvas c,float[] from,float[] to){
        path.reset();for(int i=0;i<from.length;i+=2){float x=from[i]+(to[i]-from[i])*progress,y=from[i+1]+(to[i+1]-from[i+1])*progress;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();c.drawPath(path,paint);
    }
    @Override protected void onDetachedFromWindow(){if(morph!=null)morph.cancel();progress=targetPause?1:0;super.onDetachedFromWindow();}
}
