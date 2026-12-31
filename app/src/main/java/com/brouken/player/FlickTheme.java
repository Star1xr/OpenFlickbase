package com.brouken.player;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import androidx.preference.PreferenceManager;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;

final class FlickTheme {
    static final String[] PALETTES={"Glacier","Dynamic","Embermire","Velvet Rose","Mistwave","Verdant Field","Urban Ash","Verdant Dawn"};
    static final String[] MODES={"Dark","Light","System"};
    static final String[] MOTIONS={"Material","Spring","Bounce","Fluent slide","Scale","Fade","Off"};
    static final String[] EFFECTS={"None","Rain","Snow","Fireworks","Red and gold fireworks","Fireflies","Bats","Hearts"};
    static final int[] SWATCHES={0xff4cafd6,0xff9fa8da,0xffe8734d,0xffbe789d,0xff83a9ae,0xffb2ab59,0xff9b9b9d,0xff65a75b};
    private static final int[] DARK={R.style.FlickPalette_GlacierDark,0,R.style.FlickPalette_EmberDark,R.style.FlickPalette_RoseDark,R.style.FlickPalette_MistDark,R.style.FlickPalette_FieldDark,R.style.FlickPalette_AshDark,R.style.FlickPalette_DawnDark};
    private static final int[] LIGHT={R.style.FlickPalette_GlacierLight,0,R.style.FlickPalette_EmberLight,R.style.FlickPalette_RoseLight,R.style.FlickPalette_MistLight,R.style.FlickPalette_FieldLight,R.style.FlickPalette_AshLight,R.style.FlickPalette_DawnLight};
    static SharedPreferences prefs(Context c){return PreferenceManager.getDefaultSharedPreferences(c);}
    static int palette(Context c){return Math.max(0,Math.min(PALETTES.length-1,prefs(c).getInt("flickPalette",0)));}
    static int mode(Context c){return Math.max(0,Math.min(MODES.length-1,prefs(c).getInt("flickMode",0)));}
    static int motion(Context c){return Math.max(0,Math.min(MOTIONS.length-1,prefs(c).getInt("flickMotion",0)));}
    static int effect(Context c){return Math.max(0,Math.min(EFFECTS.length-1,prefs(c).getInt("flickEffect",0)));}
    static boolean dark(Context c){return mode(c)==0||(mode(c)==2&&(c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);}
    static void apply(Activity a,boolean player){
        boolean dark=player||dark(a);
        if(!player)a.setTheme(dark?R.style.Theme_Flickbase:R.style.Theme_Flickbase_Light);
        int p=palette(a);
        if(p==1 && Build.VERSION.SDK_INT>=31 && !player) DynamicColors.applyToActivityIfAvailable(a);
        else a.getTheme().applyStyle((dark?DARK:LIGHT)[p==1?0:p],true);
    }
    static int color(Context c,int attr,int fallback){return MaterialColors.getColor(c,attr,fallback);}
    static int surface(Context c){return color(c,com.google.android.material.R.attr.colorSurface,0xff111216);}
    static int panel(Context c){return color(c,com.google.android.material.R.attr.colorSurfaceContainerHigh,0xff25272d);}
    static int onSurface(Context c){return color(c,com.google.android.material.R.attr.colorOnSurface,Color.WHITE);}
    static int muted(Context c){return color(c,com.google.android.material.R.attr.colorOnSurfaceVariant,0xffaeb0ba);}
    static int primary(Context c){return color(c,com.google.android.material.R.attr.colorPrimary,0xffc5d6ff);}
    static int onPrimary(Context c){return color(c,com.google.android.material.R.attr.colorOnPrimary,Color.BLACK);}
}
