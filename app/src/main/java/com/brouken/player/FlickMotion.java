package com.brouken.player;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.Interpolator;

/** One transition preference, used by menus, screens and appearance previews. */
final class FlickMotion {
    private static final int[] ENTER={R.anim.flick_motion_material_in,R.anim.flick_motion_spring_in,R.anim.flick_motion_bounce_in,R.anim.flick_motion_slide_in,R.anim.flick_motion_scale_in,R.anim.flick_motion_fade_in,0};
    private static final int[] EXIT={R.anim.flick_motion_material_out,R.anim.flick_motion_spring_out,R.anim.flick_motion_bounce_out,R.anim.flick_motion_slide_out,R.anim.flick_motion_scale_out,R.anim.flick_motion_fade_out,0};
    private static final int[] WINDOWS={R.style.FlickWindow_Material,R.style.FlickWindow_Spring,R.style.FlickWindow_Bounce,R.style.FlickWindow_Slide,R.style.FlickWindow_Scale,R.style.FlickWindow_Fade,R.style.FlickWindow_Off};
    static boolean enabled(int mode){return mode!=6&&(android.os.Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled());}
    static Interpolator curve(int mode){
        switch(mode){
            case 1:return new OvershootInterpolator(1.0f);
            case 2:return new BounceInterpolator();
            case 3:return new DecelerateInterpolator(2f);
            case 4:return new AccelerateDecelerateInterpolator();
            default:return new DecelerateInterpolator(1.3f);
        }
    }
    static long duration(int mode){return mode==1||mode==2?315:mode==6?0:265;}
    static void enter(View view,int mode){enter(view,mode,1);}
    static void enter(View view,int mode,int direction){enter(view,mode,direction,null);}
    static void enter(View view,int mode,int direction,Runnable done){
        view.animate().cancel();view.setAlpha(1);view.setScaleX(1);view.setScaleY(1);view.setTranslationX(0);view.setTranslationY(0);
        if(!enabled(mode)){if(done!=null)done.run();return;}
        float d=view.getResources().getDisplayMetrics().density;
        // Only the explicit Fade option uses opacity as its main animation.
        if(mode==1){view.setScaleX(.89f);view.setScaleY(.89f);}
        else if(mode==2){view.setTranslationY(-direction*d*18);}
        else if(mode==3)view.setTranslationX(direction*d*36);
        else if(mode==0){view.setTranslationX(direction*d*18);view.setAlpha(.65f);}
        else if(mode==4){view.setScaleX(.94f);view.setScaleY(.94f);}
        else if(mode==5)view.setAlpha(0);
        view.animate().alpha(1).scaleX(1).scaleY(1).translationX(0).translationY(0)
                .setDuration(duration(mode)).setInterpolator(curve(mode)).withEndAction(done).start();
    }
    /** Keep the departing view attached until its entire exit finishes. */
    static void exit(View view,int mode,int direction,Runnable done){
        view.animate().cancel();
        if(!enabled(mode)){done.run();return;}
        float d=view.getResources().getDisplayMetrics().density;
        float scale=mode==1?.89f:mode==4?.94f:1f;
        float x=mode==0?-direction*d*18:mode==3?-direction*d*36:0;
        float y=mode==2?direction*d*18:0;
        // Reverse the entry curve: settle/anticipate before moving out.
        Interpolator entrance=curve(mode);
        Interpolator reverse=t->1f-entrance.getInterpolation(1f-t);
        view.animate().scaleX(scale).scaleY(scale).translationX(x).translationY(y)
            .alpha(mode==5||mode==0?0f:1f).setDuration(duration(mode))
            .setInterpolator(reverse).withEndAction(done).start();
    }
    static void activity(Activity a){
        int mode=FlickTheme.motion(a);a.overridePendingTransition(enabled(mode)?ENTER[mode]:0,enabled(mode)?EXIT[mode]:0);
    }
    static void show(Dialog dialog,Context c){
        int mode=FlickTheme.motion(c);
        if(dialog.getWindow()!=null)dialog.getWindow().setWindowAnimations(WINDOWS[enabled(mode)?mode:6]);
        dialog.show();
    }
}
