package com.brouken.player;

import android.content.Context;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.ImageButton;

/** Media3 still owns the play/pause state; only its icon animates. */
public final class FlickPlayButton extends ImageButton {
    public FlickPlayButton(Context c,AttributeSet attrs){super(c,attrs);}
    @Override public void setImageDrawable(Drawable d){
        if(d==getDrawable())return;
        super.setImageDrawable(d);
        if(d instanceof Animatable)post(()->{if(getDrawable()==d)((Animatable)d).start();});
    }
}
