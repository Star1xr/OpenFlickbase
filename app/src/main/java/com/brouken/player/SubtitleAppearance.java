package com.brouken.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import androidx.media3.ui.CaptionStyleCompat;
import androidx.preference.PreferenceManager;

/** App-owned subtitle appearance; never changes Android accessibility settings. */
final class SubtitleAppearance {
    private final SharedPreferences prefs;
    SubtitleAppearance(Context context) { prefs = PreferenceManager.getDefaultSharedPreferences(context); }
    float scale() { return Math.max(60, Math.min(160, prefs.getInt("subtitleSize",100))) / 100f; }
    float bottom() { return Math.max(0, Math.min(20,prefs.getInt("subtitleBottom",5))) / 100f; }
    boolean embedded() { return prefs.getBoolean("subtitleStyleEmbedded", false); }
    int background() {
        switch (prefs.getString("subtitleBackground","none")) {
            case "dim": return 0x99000000;
            case "solid": return Color.BLACK;
            default: return Color.TRANSPARENT;
        }
    }
    CaptionStyleCompat style(boolean preview) {
        int foreground = "yellow".equals(prefs.getString("subtitleColor","white")) ? 0xffffe37b : Color.WHITE;
        int edge;
        switch (prefs.getString("subtitleEdge","outline")) {
            case "none": edge=CaptionStyleCompat.EDGE_TYPE_NONE; break;
            case "shadow": edge=CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW; break;
            default: edge=CaptionStyleCompat.EDGE_TYPE_OUTLINE;
        }
        return new CaptionStyleCompat(foreground,preview?background():Color.TRANSPARENT,
                Color.TRANSPARENT,edge,Color.BLACK,Typeface.create(Typeface.DEFAULT,
                prefs.getBoolean("subtitleStyleBold",false)?Typeface.BOLD:Typeface.NORMAL));
    }
}
