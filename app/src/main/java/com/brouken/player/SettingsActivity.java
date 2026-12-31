package com.brouken.player;

import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.content.Context;
import android.widget.TextView;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.view.Gravity;
import com.google.android.material.appbar.MaterialToolbar;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.media3.ui.SubtitleView;
import androidx.media3.common.text.Cue;
import java.util.Collections;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;

public class SettingsActivity extends AppCompatActivity {

    private int dp(float x){return Math.round(x * getResources().getDisplayMetrics().density);}
    @Override protected void onCreate(Bundle savedInstanceState) {
        FlickTheme.apply(this,false);
        super.onCreate(savedInstanceState);
        String page=getIntent().getStringExtra("page");
        if(page==null)page="settings";
        getWindow().setStatusBarColor(FlickTheme.surface(this));
        getWindow().setNavigationBarColor(FlickTheme.surface(this));
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(FlickTheme.surface(this));
        MaterialToolbar toolbar=new MaterialToolbar(this);
        toolbar.setTitle("about".equals(page)?"About":"subtitles".equals(page)?"Subtitle appearance":"Settings");
        toolbar.setNavigationIcon(R.drawable.flickbase_back);toolbar.setNavigationIconTint(FlickTheme.onSurface(this));toolbar.setNavigationContentDescription("Back");
        toolbar.setNavigationOnClickListener(v->finish());
        layout.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(56)));
        if("about".equals(page)){
            ScrollView scroll=new ScrollView(this);
            LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(24),dp(20),dp(24));
            TextView title=new TextView(this);title.setText("OpenFlickbase");title.setTextSize(23);content.addView(title);
            TextView details=new TextView(this);details.setText("Version "+BuildConfig.VERSION_NAME+"\n\nA local film library and player.\n\nBased on Just (Video) Player by moneytoo and contributors. Playback by AndroidX Media3.\n\nMovie metadata from Stremio Cinemeta; artwork from MetaHub and its sources. No account or API key required. Only the cleaned title is sent for matching. Your video and subtitles stay on your device.");
            details.setTextSize(14);details.setLineSpacing(dp(4),1);content.addView(details);scroll.addView(content);layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        }else{
            FrameLayout container=new FrameLayout(this);container.setId(R.id.settings);
            layout.addView(container,new LinearLayout.LayoutParams(-1,0,1));
            if(savedInstanceState==null){
                SettingsFragment fragment=new SettingsFragment();Bundle args=new Bundle();args.putString("page",page);fragment.setArguments(args);
                getSupportFragmentManager().beginTransaction().replace(R.id.settings,fragment).commit();
            }
        }
        setContentView(layout);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(layout,(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()|androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(layout);
    }
    @Override public void finish(){setResult(RESULT_OK);super.finish();overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);}

    private static class PreviewPreference extends Preference {
        PreviewPreference(Context context){super(context);setLayoutResource(R.layout.flickbase_subtitle_preview);setSelectable(false);}
        @Override public void onBindViewHolder(PreferenceViewHolder holder){
            super.onBindViewHolder(holder);
            SubtitleView view=(SubtitleView)holder.findViewById(R.id.subtitle_preview);
            SubtitleAppearance appearance=new SubtitleAppearance(getContext());
            view.setStyle(appearance.style(true));
            view.setFractionalTextSize(.17f*appearance.scale());
            view.setBottomPaddingFraction(appearance.bottom());
            view.setCues(Collections.singletonList(new Cue.Builder().setText("A little cinema.").build()));
        }
        void refresh(){notifyChanged();}
    }

    public static class SettingsFragment extends PreferenceFragmentCompat {
        PreviewPreference preview;
        private final SharedPreferences.OnSharedPreferenceChangeListener changeListener=(prefs,key)->{if(preview!=null)preview.refresh();};
        @Override public void onResume(){super.onResume();getPreferenceManager().getSharedPreferences().registerOnSharedPreferenceChangeListener(changeListener);}
        @Override public void onPause(){getPreferenceManager().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(changeListener);super.onPause();}

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.root_preferences, rootKey);
            PreferenceCategory subtitles=findPreference("subtitleSection");
            if(subtitles!=null){preview=new PreviewPreference(requireContext());preview.setOrder(-100);subtitles.addPreference(preview);}
            Bundle args=getArguments();
            if(args!=null && "subtitles".equals(args.getString("page")) && subtitles!=null){
                for(int i=getPreferenceScreen().getPreferenceCount()-1;i>=0;i--){
                    Preference pref=getPreferenceScreen().getPreference(i);
                    if(pref!=subtitles)getPreferenceScreen().removePreference(pref);
                }
            }

            compact(getPreferenceScreen());
            Preference preferenceAutoPiP = findPreference("autoPiP");
            if (preferenceAutoPiP != null) {
                preferenceAutoPiP.setEnabled(Utils.isPiPSupported(this.getContext()));
            }
            Preference preferenceFrameRateMatching = findPreference("frameRateMatching");
            if (preferenceFrameRateMatching != null) {
                preferenceFrameRateMatching.setEnabled(Build.VERSION.SDK_INT >= 23);
            }
            ListPreference listPreferenceFileAccess = findPreference("fileAccess");
            if (listPreferenceFileAccess != null) {
                List<String> entries = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.file_access_entries)));
                List<String> values = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.file_access_values)));
                if (Build.VERSION.SDK_INT < 30) {
                    int index = values.indexOf("mediastore");
                    entries.remove(index);
                    values.remove(index);
                }
                if (!Utils.hasSAFChooser(getContext().getPackageManager())) {
                    int index = values.indexOf("saf");
                    entries.remove(index);
                    values.remove(index);
                }
                listPreferenceFileAccess.setEntries(entries.toArray(new String[0]));
                listPreferenceFileAccess.setEntryValues(values.toArray(new String[0]));
            }

            ListPreference listPreferenceLanguageAudio = findPreference("languageAudio");
            if (listPreferenceLanguageAudio != null) {
                LinkedHashMap<String, String> entries = new LinkedHashMap<>();
                entries.put(Prefs.TRACK_DEFAULT, getString(R.string.pref_language_track_default));
                entries.put(Prefs.TRACK_DEVICE, getString(R.string.pref_language_track_device));
                entries.putAll(getLanguages());
                listPreferenceLanguageAudio.setEntries(entries.values().toArray(new String[0]));
                listPreferenceLanguageAudio.setEntryValues(entries.keySet().toArray(new String[0]));
            }
        }

        private void compact(PreferenceGroup group){
            for(int i=0;i<group.getPreferenceCount();i++){
                Preference child=group.getPreference(i);child.setIconSpaceReserved(false);
                if(child instanceof PreferenceGroup)compact((PreferenceGroup)child);
            }
        }
        @Override public void onDisplayPreferenceDialog(Preference preference){
            if(preference instanceof ListPreference){
                ListPreference list=(ListPreference)preference;
                new MaterialAlertDialogBuilder(requireContext()).setTitle(list.getTitle())
                    .setSingleChoiceItems(list.getEntries(), list.findIndexOfValue(list.getValue()), (dialog,which)->{
                        String value=list.getEntryValues()[which].toString();
                        if(list.callChangeListener(value))list.setValue(value);
                        dialog.dismiss();
                    }).setNegativeButton(android.R.string.cancel,null).show();
            }else super.onDisplayPreferenceDialog(preference);
        }

        @Override public void onViewCreated(@NonNull View view,@Nullable Bundle savedInstanceState){
            super.onViewCreated(view,savedInstanceState);
            getListView().setPadding(0,0,0,16);
            getListView().setClipToPadding(false);
            FlickMotion.enter(getListView(),FlickTheme.motion(requireContext()));
        }

        LinkedHashMap<String, String> getLanguages() {
            LinkedHashMap<String, String> languages = new LinkedHashMap<>();
            for (Locale locale : Locale.getAvailableLocales()) {
                try {
                    // MissingResourceException: Couldn't find 3-letter language code for zz
                    String key = locale.getISO3Language();
                    String language = locale.getDisplayLanguage();
                    if (!language.isEmpty()) {
                        int length = language.offsetByCodePoints(0, 1);
                        language = language.substring(0, length).toUpperCase(locale) + language.substring(length);
                    }
                    String value = language + " [" + key + "]";
                    languages.put(key, value);
                } catch (MissingResourceException e) {
                    e.printStackTrace();
                }
            }
            Collator collator = Collator.getInstance();
            collator.setStrength(Collator.PRIMARY);
            Utils.orderByValue(languages, collator::compare);
            return languages;
        }
    }
}