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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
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
    private static void segmented(Context c,LinearLayout body,String[] labels,int selected,Pick pick){
        MaterialButtonToggleGroup group=new MaterialButtonToggleGroup(c);group.setSingleSelection(true);group.setSelectionRequired(true);
        int[] ids=new int[labels.length];for(int i=0;i<labels.length;i++){MaterialButton button=new MaterialButton(c);button.setId(View.generateViewId());ids[i]=button.getId();
            button.setText(labels[i]);button.setAllCaps(false);button.setTextSize(13);button.setMinWidth(0);button.setInsetTop(0);button.setInsetBottom(0);
            group.addView(button,new LinearLayout.LayoutParams(0,dp(c,44),1));}
        group.check(ids[selected]);group.addOnButtonCheckedListener((g,id,isChecked)->{if(isChecked)for(int i=0;i<ids.length;i++)if(ids[i]==id){pick.set(i);break;}});
        body.addView(group,new LinearLayout.LayoutParams(-1,-2));
    }
    private static void paletteGrid(Context c,LinearLayout body,int selected,Pick pick){
        java.util.List<MaterialCardView> cards=new java.util.ArrayList<>();
        for(int r=0;r<2;r++){
            LinearLayout line=new LinearLayout(c);line.setOrientation(LinearLayout.HORIZONTAL);
            for(int k=0;k<4;k++){final int index=r*4+k;MaterialCardView card=new MaterialCardView(c);cards.add(card);card.setRadius(dp(c,10));card.setCardElevation(0);card.setCardBackgroundColor(FlickTheme.panel(c));card.setStrokeColor(FlickTheme.primary(c));card.setStrokeWidth(index==selected?dp(c,2):0);card.setClickable(true);
                LinearLayout inside=new LinearLayout(c);inside.setOrientation(LinearLayout.VERTICAL);inside.setGravity(Gravity.CENTER);inside.setPadding(dp(c,4),dp(c,10),dp(c,4),dp(c,8));
                View swatch=new View(c);GradientDrawable oval=new GradientDrawable();oval.setShape(GradientDrawable.OVAL);oval.setColor(FlickTheme.SWATCHES[index]);swatch.setBackground(oval);inside.addView(swatch,new LinearLayout.LayoutParams(dp(c,30),dp(c,30)));
                TextView label=new TextView(c);label.setText(FlickTheme.PALETTES[index]);label.setTextSize(11);label.setGravity(Gravity.CENTER);label.setMaxLines(2);inside.addView(label,new LinearLayout.LayoutParams(-1,dp(c,35)));
                card.addView(inside,new FrameLayout.LayoutParams(-1,-2));
                card.setOnClickListener(v->{for(int i=0;i<cards.size();i++)cards.get(i).setStrokeWidth(i==index?dp(c,2):0);pick.set(index);});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(c,87),1);lp.setMargins(dp(c,2),dp(c,3),dp(c,2),dp(c,3));line.addView(card,lp);
            }body.addView(line,new LinearLayout.LayoutParams(-1,-2));
        }
    }
    static void theme(Activity a){
        SharedPreferences pref=FlickTheme.prefs(a);int originalMotion=FlickTheme.motion(a);int[] choices={FlickTheme.palette(a),FlickTheme.mode(a),FlickTheme.motion(a)};
        LinearLayout body=column(a);MaterialCardView sample=new MaterialCardView(a);sample.setRadius(dp(a,12));sample.setCardElevation(0);sample.setCardBackgroundColor(FlickTheme.panel(a));
        FrameLayout scene=new FrameLayout(a);sample.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        TextView title=new TextView(a);title.setText("OpenFlickbase");title.setTextSize(22);title.setGravity(Gravity.CENTER);title.setTextColor(FlickTheme.onSurface(a));scene.addView(title,new FrameLayout.LayoutParams(-1,-1));
        body.addView(sample,new LinearLayout.LayoutParams(-1,dp(a,108)));
        heading(a,body,"Color palette");paletteGrid(a,body,choices[0],i->{choices[0]=i;sample.setCardBackgroundColor(FlickTheme.SWATCHES[i]);title.setTextColor(android.graphics.Color.BLACK);});
        heading(a,body,"Appearance");segmented(a,body,FlickTheme.MODES,choices[1],i->choices[1]=i);
        heading(a,body,"Menu transitions");TextView motionNote=new TextView(a);motionNote.setTextSize(12);motionNote.setTextColor(FlickTheme.muted(a));body.addView(motionNote);
        String[] explanations={"Moves between screens with a soft fade.","Expands with a small, soft overshoot.","Drops and rebounds, gradually settling.","Slides horizontally without fading.","Changes size without bouncing.","Only changes opacity.","No transition."};
        motionNote.setText(explanations[choices[2]]);
        chips(a,body,FlickTheme.MOTIONS,choices[2],null,i->{choices[2]=i;motionNote.setText(explanations[i]);FlickMotion.enter(sample,i);});
        FlickMotion.show(new MaterialAlertDialogBuilder(a).setTitle("Appearance").setView(scroll(a,body)).setNegativeButton("Cancel",null)
                .setPositiveButton("Apply",(d,i)->{pref.edit().putInt("flickPalette",choices[0]).putInt("flickMode",choices[1]).remove("flickEffect").putInt("flickMotion",choices[2]).apply();a.getWindow().getDecorView().postDelayed(a::recreate,FlickMotion.enabled(originalMotion)?FlickMotion.duration(originalMotion)+60:0);}).create(),a);
    }
    interface SpeedChange {void set(float value);}
    static View speedContent(Activity a,float current,SpeedChange change){
        LinearLayout body=column(a);body.setPadding(dp(a,12),dp(a,6),dp(a,12),dp(a,8));
        LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(a,2),dp(a,6),dp(a,2),0);
        TextView title=new TextView(a);title.setText("Playback speed");title.setTextSize(13);title.setTextColor(FlickTheme.onSurface(a));header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=new TextView(a);value.setTextColor(FlickTheme.primary(a));value.setTextSize(18);value.setGravity(Gravity.END);
        value.setText(String.format(java.util.Locale.US,"%.2f×",current));header.addView(value);body.addView(header);
        Slider slider=new Slider(a);slider.setValueFrom(.25f);slider.setValueTo(2f);slider.setStepSize(.25f);
        slider.setValue(Math.max(.25f,Math.min(2f,Math.round(current*4)/4f)));body.addView(slider,new LinearLayout.LayoutParams(-1,dp(a,46)));
        slider.addOnChangeListener((view,v,user)->{if(user){value.setText(String.format(java.util.Locale.US,"%.2f×",v));change.set(v);}});
        LinearLayout shortcuts=new LinearLayout(a);shortcuts.setGravity(Gravity.CENTER);body.addView(shortcuts);
        for(float preset:new float[]{.5f,1f,1.5f,2f}){
            MaterialButton button=new MaterialButton(a);button.setText(preset==1?"1×":Float.toString(preset)+"×");button.setTextSize(12);button.setAllCaps(false);
            button.setMinWidth(0);button.setInsetTop(0);button.setInsetBottom(0);button.setPadding(0,0,0,0);button.setCornerRadius(dp(a,6));
            button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(FlickTheme.surface(a)));button.setTextColor(FlickTheme.onSurface(a));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(a,38),1);lp.setMargins(dp(a,3),0,dp(a,3),0);shortcuts.addView(button,lp);
            button.setOnClickListener(v->{slider.setValue(preset);value.setText(String.format(java.util.Locale.US,"%.2f×",preset));change.set(preset);});
        }
        return body;
    }
    static void about(Activity a){
        FlickMotion.show(new MaterialAlertDialogBuilder(a).setTitle("OpenFlickbase "+BuildConfig.VERSION_NAME)
            .setMessage("A library for films stored on your device.\n\nBased on Just (Video) Player by moneytoo and contributors. Plays video using AndroidX Media3. Film data comes from Cinemeta; artwork from MetaHub.\n\nMenu transitions are inspired by ZalithLauncher2.")
            .setPositiveButton("Close",null).create(),a);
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
        update.run();FlickMotion.show(new MaterialAlertDialogBuilder(a).setTitle("Subtitles").setView(scroll(a,body)).setPositiveButton("Done",null).create(),a);
    }
    private static int index(String[] values,String value){for(int i=0;i<values.length;i++)if(values[i].equals(value))return i;return 0;}
    private static void toggle(Context c,LinearLayout body,SharedPreferences p,String title,String key,boolean fallback,Runnable update){
        MaterialSwitch s=new MaterialSwitch(c);s.setText(title);s.setChecked(p.getBoolean(key,fallback));s.setMinHeight(dp(c,48));body.addView(s);s.setOnCheckedChangeListener((button,ch)->{p.edit().putBoolean(key,ch).apply();update.run();});
    }
}
