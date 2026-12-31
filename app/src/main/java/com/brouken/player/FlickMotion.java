package com.brouken.player;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.AnimationUtils;
import android.view.animation.LinearInterpolator;
import java.util.WeakHashMap;

/** Motion curves shared by view and window transitions. */
final class FlickMotion {
    private static final int[] ENTER={R.anim.flick_motion_material_in,R.anim.flick_motion_spring_in,R.anim.flick_motion_bounce_in,R.anim.flick_motion_slide_in,R.anim.flick_motion_scale_in,R.anim.flick_motion_fade_in,0};
    private static final int[] EXIT={R.anim.flick_motion_material_out,R.anim.flick_motion_spring_out,R.anim.flick_motion_bounce_out,R.anim.flick_motion_slide_out,R.anim.flick_motion_scale_out,R.anim.flick_motion_fade_out,0};
    private static final int[] WINDOWS={R.style.FlickWindow_Material,R.style.FlickWindow_Spring,R.style.FlickWindow_Bounce,R.style.FlickWindow_Slide,R.style.FlickWindow_Scale,R.style.FlickWindow_Fade,R.style.FlickWindow_Off};
    private static final WeakHashMap<View,ValueAnimator> running=new WeakHashMap<>();
    static boolean enabled(int mode){return mode!=6&&(android.os.Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled());}
    static Interpolator soft(Context c){return AnimationUtils.loadInterpolator(c,R.anim.flick_motion_soft);}
    private static Interpolator curve(Context c,int mode,boolean exit){
        int id=mode==1?(exit?R.anim.flick_motion_spring_exit_curve:R.anim.flick_motion_spring_curve):
               mode==2?(exit?R.anim.flick_motion_bounce_exit_curve:R.anim.flick_motion_bounce_curve):R.anim.flick_motion_soft;
        return AnimationUtils.loadInterpolator(c,id);
    }
    static long duration(int mode){return mode==1||mode==2?380:mode==6?0:300;}
    static void enter(View view,int mode){enter(view,mode,1);}
    static void enter(View view,int mode,int direction){animate(view,mode,direction,false,false,null);}
    static void enterScreen(View view,int mode,int direction,Runnable done){animate(view,mode,direction,false,true,done);}
    static void exit(View view,int mode,int direction,Runnable done){animate(view,mode,direction,true,true,done);}

    private static void animate(View v,int mode,int direction,boolean exit,boolean screen,Runnable done){
        ValueAnimator old=running.remove(v);if(old!=null)old.cancel();v.animate().cancel();
        if(!enabled(mode)){v.setAlpha(1);v.setScaleX(1);v.setScaleY(1);v.setTranslationX(0);v.setTranslationY(0);if(done!=null)done.run();return;}
        float d=v.getResources().getDisplayMetrics().density;
        float scale=mode==1?.89f:mode==4?.94f:1f;
        float x=(mode==0?18:mode==3?32:0)*direction*d*(exit?-1:1);
        float y=mode==2?-direction*d*24*(exit?-1:1):0;
        float startAlpha=screen||mode==5?0f:mode==0?.65f:1f;
        Interpolator movement=curve(v.getContext(),mode,exit),opacity=soft(v.getContext());
        java.util.function.Consumer<Float> frame=t->{
            float m=movement.getInterpolation(t);
            float offset=exit?m:1f-m;
            float size=1f+(scale-1f)*offset;
            v.setScaleX(size);v.setScaleY(size);v.setTranslationX(x*offset);v.setTranslationY(y*offset);
            float fade=opacity.getInterpolation(t);
            v.setAlpha(exit?1f-fade:startAlpha+(1f-startAlpha)*fade);
        };
        frame.accept(0f);
        ValueAnimator animator=ValueAnimator.ofFloat(0f,1f);running.put(v,animator);
        animator.setDuration(duration(mode));animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a->frame.accept((Float)a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter(){
            private boolean cancelled;
            @Override public void onAnimationCancel(Animator a){cancelled=true;}
            @Override public void onAnimationEnd(Animator a){
                if(running.get(v)==animator)running.remove(v);
                if(cancelled)return;
                frame.accept(1f);if(done!=null)done.run();
            }
        });
        animator.start();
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
