package com.brouken.player;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.media3.common.text.Cue;
import androidx.media3.ui.SubtitleView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import java.util.Collections;

final class FlickDialogs {
    private static int dp(Context c,float value){return Math.round(c.getResources().getDisplayMetrics().density*value);}
    private static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(c,20),dp(c,4),dp(c,20),dp(c,12));return l;}
    private static ScrollView scroll(Context c,LinearLayout body){ScrollView s=new ScrollView(c);s.setFillViewport(false);s.addView(body);return s;}
    private static void heading(Context c,LinearLayout l,String title){TextView t=new TextView(c);t.setText(title);t.setTextSize(13);t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);t.setPadding(0,dp(c,14),0,dp(c,4));l.addView(t);}
    private interface Pick{void set(int i);}
    private static void chips(Context c,LinearLayout l,String[] labels,int selected,int[] swatches,Pick pick){
        ChipGroup group=new ChipGroup(c);group.setSingleSelection(true);group.setSelectionRequired(true);
        for(int i=0;i<labels.length;i++){
            final int index=i;Chip chip=new Chip(c);chip.setId(View.generateViewId());chip.setText(labels[i]);chip.setCheckable(true);
            if(swatches!=null){GradientDrawable color=new GradientDrawable();color.setShape(GradientDrawable.OVAL);color.setColor(swatches[i]);color.setSize(dp(c,18),dp(c,18));chip.setChipIcon(color);chip.setChipIconVisible(true);}
            group.addView(chip);chip.setChecked(i==selected);
            chip.setOnClickListener(v->{if(chip.isChecked())pick.set(index);});
        }l.addView(group);
    }
    static void theme(Activity a){
        SharedPreferences pref=FlickTheme.prefs(a);int[] choices={FlickTheme.palette(a),FlickTheme.mode(a),FlickTheme.effect(a),FlickTheme.motion(a)};
        LinearLayout body=column(a);MaterialCardView sample=new MaterialCardView(a);sample.setRadius(dp(a,22));sample.setCardElevation(0);sample.setCardBackgroundColor(FlickTheme.panel(a));
        FrameLayout scene=new FrameLayout(a);sample.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        TextView title=new TextView(a);title.setText("OpenFlickbase");title.setTextSize(22);title.setGravity(Gravity.CENTER);title.setTextColor(FlickTheme.onSurface(a));scene.addView(title,new FrameLayout.LayoutParams(-1,-1));
        FlickEffects effects=new FlickEffects(a,choices[2]);scene.addView(effects,new FrameLayout.LayoutParams(-1,-1));body.addView(sample,new LinearLayout.LayoutParams(-1,dp(a,108)));
        heading(a,body,"Color");chips(a,body,FlickTheme.PALETTES,choices[0],FlickTheme.SWATCHES,i->{choices[0]=i;sample.setCardBackgroundColor(FlickTheme.SWATCHES[i]);title.setTextColor(android.graphics.Color.BLACK);});
        heading(a,body,"Appearance");chips(a,body,FlickTheme.MODES,choices[1],null,i->choices[1]=i);
        heading(a,body,"Menu transitions");chips(a,body,FlickTheme.MOTIONS,choices[3],null,i->{choices[3]=i;FlickMotion.enter(sample,i);});
        heading(a,body,"Library effects");chips(a,body,FlickTheme.EFFECTS,choices[2],null,i->{choices[2]=i;effects.setEffect(i);});
        new MaterialAlertDialogBuilder(a).setTitle("Appearance").setView(scroll(a,body)).setNegativeButton("Cancel",null)
                .setPositiveButton("Apply",(d,i)->{pref.edit().putInt("flickPalette",choices[0]).putInt("flickMode",choices[1]).putInt("flickEffect",choices[2]).putInt("flickMotion",choices[3]).apply();a.recreate();}).show();
    }
    static void about(Activity a){
        new MaterialAlertDialogBuilder(a).setTitle("OpenFlickbase "+BuildConfig.VERSION_NAME)
            .setMessage("A library for films stored on your device.\n\nBased on Just (Video) Player by moneytoo and contributors. Plays video using AndroidX Media3. Film data comes from Cinemeta; artwork from MetaHub.\n\nTheme effects are independently implemented, inspired by ZalithLauncher2.")
            .setPositiveButton("Close",null).show();
    }
    static void subtitles(Activity a,Runnable changed){
        SharedPreferences prefs=FlickTheme.prefs(a);LinearLayout body=column(a);
        MaterialCardView card=new MaterialCardView(a);card.setRadius(dp(a,16));card.setCardElevation(0);card.setCardBackgroundColor(0xff384253);
        SubtitleView preview=new SubtitleView(a);card.addView(preview,new FrameLayout.LayoutParams(-1,-1));body.addView(card,new LinearLayout.LayoutParams(-1,dp(a,114)));
        Runnable update=()->{SubtitleAppearance app=new SubtitleAppearance(a);preview.setStyle(app.style(true));preview.setFractionalTextSize(.17f*app.scale());preview.setBottomPaddingFraction(app.bottom());preview.setCues(Collections.singletonList(new Cue.Builder().setText("Subtitle preview").build()));if(changed!=null)changed.run();};
        heading(a,body,"Text size");Slider size=new Slider(a);size.setValueFrom(60);size.setValueTo(160);size.setStepSize(5);size.setValue(Math.max(60,Math.min(160,prefs.getInt("subtitleSize",100))));body.addView(size);
        size.addOnChangeListener((s,v,user)->{if(user){prefs.edit().putInt("subtitleSize",(int)v).apply();update.run();}});
        heading(a,body,"Position");Slider position=new Slider(a);position.setValueFrom(0);position.setValueTo(20);position.setStepSize(1);position.setValue(Math.max(0,Math.min(20,prefs.getInt("subtitleBottom",5))));body.addView(position);
        position.addOnChangeListener((s,v,user)->{if(user){prefs.edit().putInt("subtitleBottom",(int)v).apply();update.run();}});
        heading(a,body,"Text color");String[] colors={"white","yellow"};chips(a,body,new String[]{"White","Warm yellow"},"yellow".equals(prefs.getString("subtitleColor","white"))?1:0,null,i->{prefs.edit().putString("subtitleColor",colors[i]).apply();update.run();});
        heading(a,body,"Background");String[] bg={"none","dim","solid"};chips(a,body,new String[]{"None","Translucent","Black"},index(bg,prefs.getString("subtitleBackground","none")),null,i->{prefs.edit().putString("subtitleBackground",bg[i]).apply();update.run();});
        heading(a,body,"Text edge");String[] edge={"outline","shadow","none"};chips(a,body,new String[]{"Outline","Shadow","None"},index(edge,prefs.getString("subtitleEdge","outline")),null,i->{prefs.edit().putString("subtitleEdge",edge[i]).apply();update.run();});
        toggle(a,body,prefs,"Bold text","subtitleStyleBold",false,update);toggle(a,body,prefs,"Use embedded styles","subtitleStyleEmbedded",false,update);
        update.run();new MaterialAlertDialogBuilder(a).setTitle("Subtitles").setView(scroll(a,body)).setPositiveButton("Done",null).show();
    }
    private static int index(String[] values,String value){for(int i=0;i<values.length;i++)if(values[i].equals(value))return i;return 0;}
    private static void toggle(Context c,LinearLayout body,SharedPreferences p,String title,String key,boolean fallback,Runnable update){
        MaterialSwitch s=new MaterialSwitch(c);s.setText(title);s.setChecked(p.getBoolean(key,fallback));s.setMinHeight(dp(c,48));body.addView(s);s.setOnCheckedChangeListener((button,ch)->{p.edit().putBoolean(key,ch).apply();update.run();});
    }
}
