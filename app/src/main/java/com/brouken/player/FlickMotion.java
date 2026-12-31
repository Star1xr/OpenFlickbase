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
            case 1:return new OvershootInterpolator(.38f);
            case 2:return new OvershootInterpolator(.7f);
            case 3:return new DecelerateInterpolator(2f);
            case 4:return new AccelerateDecelerateInterpolator();
            default:return new DecelerateInterpolator(1.3f);
        }
    }
    static long duration(int mode){return mode==1||mode==2?250:mode==6?0:240;}
    static void enter(View view,int mode){
        view.animate().cancel();view.setAlpha(1);view.setScaleX(1);view.setScaleY(1);view.setTranslationX(0);view.setTranslationY(0);
        if(!enabled(mode))return;
        float d=view.getResources().getDisplayMetrics().density;
        view.setAlpha(mode==1||mode==2?.97f:.83f);
        if(mode==1){view.setTranslationX(8*d);view.setScaleX(.99f);view.setScaleY(.99f);}
        else if(mode==2){view.setTranslationY(6*d);view.setScaleX(.99f);view.setScaleY(.99f);}
        else if(mode==3)view.setTranslationX(24*d);
        else if(mode==4){view.setScaleX(.94f);view.setScaleY(.94f);}
        else if(mode==0)view.setTranslationY(7*d);
        // Fade mode has no movement.
        view.animate().alpha(1).scaleX(1).scaleY(1).translationX(0).translationY(0)
                .setDuration(duration(mode)).setInterpolator(curve(mode)).start();
    }
}
