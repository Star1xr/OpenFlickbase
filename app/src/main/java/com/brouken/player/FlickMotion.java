package com.brouken.player;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.Interpolator;

/** Android interpolators for the selectable menu transition, independent of background effects. */
final class FlickMotion {
    static boolean enabled(int mode){return mode!=6&&(android.os.Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled());}
    static Interpolator curve(int mode){
        switch(mode){
            case 1:return new OvershootInterpolator(1.25f);
            case 2:return new BounceInterpolator();
            case 3:return new DecelerateInterpolator(2f);
            case 4:return new AccelerateDecelerateInterpolator();
            default:return new DecelerateInterpolator(1.3f);
        }
    }
    static long duration(int mode){return mode==1||mode==2?380:mode==6?0:240;}
    static void enter(View view,int mode){
        view.animate().cancel();view.setAlpha(1);view.setScaleX(1);view.setScaleY(1);view.setTranslationX(0);view.setTranslationY(0);
        if(!enabled(mode))return;
        float d=view.getResources().getDisplayMetrics().density;
        view.setAlpha(mode==1||mode==2?.88f:.65f);
        if(mode==1){view.setTranslationX(20*d);view.setScaleX(.965f);view.setScaleY(.965f);}
        else if(mode==2){view.setTranslationY(15*d);view.setScaleX(.96f);view.setScaleY(.96f);}
        else if(mode==3)view.setTranslationX(24*d);
        else if(mode==4){view.setScaleX(.94f);view.setScaleY(.94f);}
        else if(mode==0)view.setTranslationY(7*d);
        // Fade mode has no movement.
        view.animate().alpha(1).scaleX(1).scaleY(1).translationX(0).translationY(0)
                .setDuration(duration(mode)).setInterpolator(curve(mode)).start();
    }
}
