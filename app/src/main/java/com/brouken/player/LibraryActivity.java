package com.brouken.player;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.transition.MaterialSharedAxis;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import androidx.transition.TransitionManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONObject;
import java.util.List;

public final class LibraryActivity extends AppCompatActivity {
    private int BG,PANEL,TEXT,MUTE,ACCENT,ON_ACCENT;
    private static final int ADD = 901, ART = 902, SUB = 903;
    private String selected;
    private String lastRenderedSelected;
    private LinearLayout root;
    private FrameLayout scene;
    private DrawerLayout drawer;
    private String genre="";
    private int sort=0;
    private AlertDialog loading;
    private final java.util.Set<String> genreAttempted=new java.util.HashSet<>();
    private int op = 0;
    private final java.util.Set<String> autoAttempted = new java.util.HashSet<>();

    @Override public void onCreate(Bundle saved) {
        FlickTheme.apply(this,false);
        super.onCreate(saved);
        BG=FlickTheme.surface(this);PANEL=FlickTheme.panel(this);TEXT=FlickTheme.onSurface(this);MUTE=FlickTheme.muted(this);ACCENT=FlickTheme.primary(this);ON_ACCENT=FlickTheme.onPrimary(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        sort=Math.max(0,Math.min(4,FlickTheme.prefs(this).getInt("flickSort",0)));
        if (saved != null) { selected = saved.getString("selected"); genre=saved.getString("genre","");sort=saved.getInt("sort",0); }
        drawer = new DrawerLayout(this);
        scene = new FrameLayout(this); scene.setBackgroundColor(BG);
        drawer.addView(scene, new DrawerLayout.LayoutParams(-1,-1));
        // A real drawer child, not an outlined NavigationView. The latter can
        // clip its own menu away on older Android implementations.
        FrameLayout navigation=new FrameLayout(this);
        navigation.setBackground(shape(PANEL,26));
        navigation.setElevation(dp(12));navigation.setClickable(true);
        DrawerLayout.LayoutParams navParams=new DrawerLayout.LayoutParams(dp(Math.min(300,Math.max(220,getResources().getConfiguration().screenWidthDp*.53f))),-1,Gravity.START);
        drawer.addView(navigation,navParams);drawer.setScrimColor(0x66000000);
        ScrollView menuScroll=new ScrollView(this);menuScroll.setFillViewport(false);
        navigation.addView(menuScroll,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout menu=vertical();menu.setPadding(dp(10),dp(24),dp(10),dp(20));menuScroll.addView(menu);
        TextView name=label("OpenFlickbase",20,TEXT,true);name.setPadding(dp(14),dp(10),dp(10),dp(18));menu.addView(name);
        drawerRow(menu,"Library",R.drawable.flickbase_library,()->{selected=null;genre="";render(true);});
        drawerRow(menu,"Appearance",R.drawable.flickbase_palette,()->FlickDialogs.theme(this));
        drawerRow(menu,"Settings",R.drawable.flickbase_settings,()->openSettings("settings"));
        drawerRow(menu,"Subtitles",R.drawable.flickbase_subtitles,()->FlickDialogs.subtitles(this,null));
        drawerRow(menu,"About",R.drawable.flickbase_info,()->FlickDialogs.about(this));
        ViewCompat.setOnApplyWindowInsetsListener(navigation,(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left,bars.top,0,bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        setContentView(drawer);
    }
    @Override protected void onResume() { super.onResume(); render(false); }
    @Override protected void onSaveInstanceState(Bundle out) { out.putString("selected", selected); out.putString("genre",genre);out.putInt("sort",sort); super.onSaveInstanceState(out); }
    @Override public void onBackPressed() {
        if(drawer.isDrawerOpen(Gravity.START)){drawer.closeDrawer(Gravity.START);} else if (selected != null) { selected = null; render(true); } else super.onBackPressed();
    }

    private void drawerRow(LinearLayout menu,String text,int icon,Runnable action){
        MaterialButton row=(MaterialButton)button(text,false,()->{
            drawer.closeDrawer(Gravity.START);drawer.postDelayed(action,180);
        });
        row.setBackgroundTintList(ColorStateList.valueOf(PANEL));row.setTextColor(TEXT);row.setIconResource(icon);
        row.setIconTint(ColorStateList.valueOf(TEXT));row.setIconGravity(MaterialButton.ICON_GRAVITY_START);row.setIconPadding(dp(16));
        row.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);row.setTextSize(14);row.setCornerRadius(dp(20));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(52));params.bottomMargin=dp(4);menu.addView(row,params);
    }

    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, float radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView label(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(text); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }
    private TextView button(String text, boolean primary, Runnable action) {
        MaterialButton t = new MaterialButton(this);
        t.setText(text);t.setTextSize(13);t.setTextColor(primary ? ON_ACCENT : TEXT);t.setAllCaps(false);
        t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setInsetTop(0);t.setInsetBottom(0);
        t.setCornerRadius(dp(14));t.setBackgroundTintList(ColorStateList.valueOf(primary?ACCENT:PANEL));
        t.setRippleColor(ColorStateList.valueOf(0x44888888));
        t.setPadding(dp(12),dp(6),dp(12),dp(6));t.setOnClickListener(v -> action.run()); return t;
    }
    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void gap(LinearLayout l, int size) { View v = new View(this); l.addView(v, new LinearLayout.LayoutParams(1, dp(size))); }
    private void addRowButton(LinearLayout l, TextView b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(dp(8)); l.addView(b,p);
    }
    private void render(boolean animate) {
        if (isFinishing() || isDestroyed()) return;
        JSONObject film = selected == null ? null : FilmStore.get(this, selected);
        if (film == null) selected = null;
        root = vertical(); root.setBackgroundColor(BG);
        int motionStyle=FlickTheme.motion(this);
        boolean screenChanged=!java.util.Objects.equals(lastRenderedSelected,selected);
        lastRenderedSelected=selected;
        animate=animate&&screenChanged;
        if (animate && motionStyle==0 && FlickMotion.enabled(motionStyle) && scene.getChildCount() > 0) {
            androidx.transition.Transition motion=selected!=null?new MaterialSharedAxis(MaterialSharedAxis.X,true):new MaterialFadeThrough();
            motion.setDuration(260L);TransitionManager.beginDelayedTransition(scene,motion);
        }
        scene.removeAllViews();
        scene.addView(root,new FrameLayout.LayoutParams(-1,-1));
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
        if (selected == null) library(); else detail(film);
        if(animate && motionStyle!=0)FlickMotion.enter(root,motionStyle);
    }
    private void library() {
        MaterialToolbar toolbar=new MaterialToolbar(this);
        toolbar.setTitle("OpenFlickbase"); toolbar.setTitleTextColor(TEXT);
        toolbar.setNavigationIcon(R.drawable.flickbase_menu);
        toolbar.setNavigationContentDescription("Open navigation");
        toolbar.setNavigationOnClickListener(v -> drawer.openDrawer(Gravity.START,true));
        toolbar.getMenu().add(0,11,0,"Sort").setIcon(R.drawable.flickbase_sort).setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.getMenu().add(0,12,1,"Appearance").setIcon(R.drawable.flickbase_palette).setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.getMenu().add(0,13,2,"Add film").setIcon(R.drawable.flickbase_add).setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.setNavigationIconTint(TEXT);
        for(int i=0;i<toolbar.getMenu().size();i++)toolbar.getMenu().getItem(i).getIcon().setTint(TEXT);
        toolbar.setOnMenuItemClickListener(item->{if(item.getItemId()==11)sortDialog();else if(item.getItemId()==12)FlickDialogs.theme(this);else pick(ADD,"video/*");return true;});
        root.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(56)));
        List<JSONObject> allFilms=FilmStore.list(this);
        refreshGenres(allFilms);
        java.util.TreeSet<String> genres=new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(JSONObject f:allFilms)genres.addAll(FilmMetadata.genreList(f));
        if(!genre.isEmpty()&&!genres.contains(genre))genre="";
        List<JSONObject> films=new java.util.ArrayList<>(allFilms);
        if(!genre.isEmpty())films.removeIf(f->!FilmMetadata.genreList(f).contains(genre));
        if(sort==1)films.sort((a,b)->a.optString("title").compareToIgnoreCase(b.optString("title")));
        if(sort==2)films.sort((a,b)->b.optString("title").compareToIgnoreCase(a.optString("title")));
        if(sort==3)films.sort((a,b)->b.optString("year").compareTo(a.optString("year")));
        if(sort==4)films.sort((a,b)->a.optString("year","9999").compareTo(b.optString("year","9999")));
        TextView heading=label("Library",20,TEXT,true);heading.setPadding(dp(16),dp(6),dp(16),dp(2));root.addView(heading);
        TextView count=label(films.size()+(films.size()==1?" film":" films"),12,MUTE,false);count.setPadding(dp(16),0,dp(16),dp(4));root.addView(count);
        if(!genres.isEmpty()){
            android.widget.HorizontalScrollView strip=new android.widget.HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
            ChipGroup tabs=new ChipGroup(this);tabs.setSingleSelection(true);tabs.setSelectionRequired(true);tabs.setSingleLine(true);
            tabs.setPadding(dp(12),0,dp(12),dp(4));java.util.List<String> names=new java.util.ArrayList<>();names.add("");names.addAll(genres);
            for(String name:names){Chip chip=new Chip(this);chip.setId(View.generateViewId());chip.setText(name.isEmpty()?"All genres":name);chip.setCheckable(true);tabs.addView(chip);chip.setChecked(name.equals(genre));chip.setOnClickListener(v->{genre=name;render(true);});}
            strip.addView(tabs);root.addView(strip);
        }
        if(films.isEmpty()){
            LinearLayout empty=vertical();empty.setGravity(Gravity.CENTER);empty.setPadding(dp(24),dp(16),dp(24),dp(16));
            ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.flickbase_library);icon.setColorFilter(ACCENT);empty.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));
            gap(empty,12);TextView title=label(allFilms.isEmpty()?"No films yet":"No films in this category",18,TEXT,true);title.setGravity(Gravity.CENTER);empty.addView(title);
            TextView copy=label(allFilms.isEmpty()?"Add a film from your device to get started.":"Choose another genre.",14,MUTE,false);copy.setGravity(Gravity.CENTER);empty.addView(copy);gap(empty,18);
            MaterialButton add=(MaterialButton)button(allFilms.isEmpty()?"Add film":"Clear filter",true,()->{if(allFilms.isEmpty())pick(ADD,"video/*");else{genre="";render(true);}});add.setIconResource(R.drawable.flickbase_add);empty.addView(add);
            root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));return;
        }
        RecyclerView grid = new RecyclerView(this);
        int width = getResources().getConfiguration().screenWidthDp;
        int columns = Math.max(2, Math.min(10, (width-24)/124));
        grid.setLayoutManager(new GridLayoutManager(this,columns)); grid.setClipToPadding(false);
        grid.setPadding(dp(10),dp(3),dp(10),dp(16));
        grid.setAdapter(new Cards(films, columns));
        root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void sortDialog(){
        String[] choices={"Date added","Title A–Z","Title Z–A","Year, newest first","Year, oldest first"};
        new MaterialAlertDialogBuilder(this).setTitle("Sort films").setSingleChoiceItems(choices,sort,(d,i)->{sort=i;FlickTheme.prefs(this).edit().putInt("flickSort",i).apply();d.dismiss();render(true);}).setNegativeButton("Cancel",null).show();
    }
    private void refreshGenres(List<JSONObject> films){
        for(JSONObject movie:films){
            String id=movie.optString("imdbId"),uri=movie.optString("uri");
            if(id.isEmpty()||movie.has("genres")||!genreAttempted.add(uri))continue;
            FilmArtwork.IO.execute(()->{
                try{JSONObject meta=FilmMetadata.details(id);org.json.JSONArray genres=FilmMetadata.genres(meta);
                    runOnUiThread(()->{if(isDestroyed()||isFinishing())return;JSONObject current=FilmStore.get(this,uri);
                        if(current==null||!id.equals(current.optString("imdbId")))return;FilmStore.field(current,"genres",genres);FilmStore.put(this,current);if(selected==null)render(false);});
                }catch(Exception ignored){}
            });
        }
    }
    private class Cards extends RecyclerView.Adapter<Cards.Holder> {
        final List<JSONObject> films; final int cols;
        Cards(List<JSONObject> f,int c){films=f;cols=c;}
        @Override public Holder onCreateViewHolder(ViewGroup parent,int type) {
            MaterialCardView frame=new MaterialCardView(LibraryActivity.this);
            RecyclerView.LayoutParams fp=new RecyclerView.LayoutParams(-1,-2);fp.setMargins(dp(5),dp(5),dp(5),dp(8));frame.setLayoutParams(fp);
            frame.setRadius(dp(18));frame.setCardBackgroundColor(PANEL);frame.setCardElevation(dp(1));frame.setStrokeWidth(0);frame.setRippleColor(ColorStateList.valueOf((ACCENT&0x00ffffff)|0x33000000));
            frame.setClickable(true);frame.setFocusable(true);
            LinearLayout card = vertical(); card.setPadding(dp(4),dp(4),dp(4),dp(8));
            frame.addView(card,new FrameLayout.LayoutParams(-1,-2));
            FrameLayout poster = new FrameLayout(LibraryActivity.this); poster.setBackground(shape(PANEL,12)); poster.setClipToOutline(true);
            ImageView image = new ImageView(LibraryActivity.this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.addView(image,new FrameLayout.LayoutParams(-1,-1));
            ImageView fallback=new ImageView(LibraryActivity.this);fallback.setImageResource(R.drawable.flickbase_library);fallback.setColorFilter(MUTE);poster.addView(fallback,new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));
            image.bringToFront();
            CircularProgressIndicator spinner=new CircularProgressIndicator(LibraryActivity.this);spinner.setIndeterminate(true);spinner.setIndicatorSize(dp(24));spinner.setTrackThickness(dp(2));poster.addView(spinner,new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));
            TextView badge = label("",11,TEXT,true); badge.setPadding(dp(7),dp(4),dp(7),dp(4)); badge.setBackground(shape(0xc8101114,5));
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START); bp.setMargins(dp(6),0,0,dp(6)); poster.addView(badge,bp);
            int width = getResources().getConfiguration().screenWidthDp - 20;
            card.addView(poster,new LinearLayout.LayoutParams(-1,dp((width/(float)cols-18)*1.50f)));
            TextView title = label("",13,TEXT,true); title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(9); card.addView(title,tp);
            TextView sub = label("",12,MUTE,false); card.addView(sub);
            LinearProgressIndicator track=new LinearProgressIndicator(LibraryActivity.this);track.setTrackThickness(dp(3));track.setTrackCornerRadius(dp(2));track.setIndicatorColor(ACCENT);track.setMax(1000);
            LinearLayout.LayoutParams pr=new LinearLayout.LayoutParams(-1,dp(5));pr.topMargin=dp(6);card.addView(track,pr);
            return new Holder(frame,image,badge,title,sub,track,spinner,fallback);
        }
        @Override public void onBindViewHolder(Holder h,int pos) {
            JSONObject f = films.get(pos);
            h.title.setText(f.optString("title")); h.sub.setText(f.optString("year",""));
            String ed=f.optString("edition"); h.badge.setText(ed); h.badge.setVisibility(ed.isEmpty()?View.GONE:View.VISIBLE);
            h.spinner.setVisibility(View.VISIBLE);h.fallback.setVisibility(View.GONE);
            FilmArtwork.load(LibraryActivity.this,h.image,f.optString("localArt"),f.optString("poster"),f.optString("uri"),false,()->{h.spinner.setVisibility(View.GONE);h.fallback.setVisibility(h.image.getDrawable()==null?View.VISIBLE:View.GONE);});
            long duration=f.optLong("duration"), position=f.optLong("position");
            h.track.setVisibility(duration>0 && position>0? View.VISIBLE:View.INVISIBLE);
            h.track.setProgressCompat(duration<=0?0:(int)(1000*Math.min(1f,position/(float)duration)),false);
            h.itemView.animate().cancel();h.itemView.setAlpha(1);h.itemView.setScaleX(1);h.itemView.setScaleY(1);h.itemView.setTranslationX(0);h.itemView.setTranslationY(0);
            h.itemView.setOnClickListener(v -> {selected=f.optString("uri"); render(true); if(f.optString("imdbId").isEmpty() && f.optString("localArt").isEmpty() && autoAttempted.add(selected)) matchFilm(f,f.optString("title"),true);});
        }
        @Override public int getItemCount(){return films.size();}
        class Holder extends RecyclerView.ViewHolder {
            final ImageView image,fallback; final TextView badge,title,sub; final LinearProgressIndicator track;final CircularProgressIndicator spinner;
            Holder(View v,ImageView i,TextView b,TextView t,TextView s,LinearProgressIndicator track,CircularProgressIndicator spinner,ImageView fallback){super(v);image=i;badge=b;title=t;sub=s;this.track=track;this.spinner=spinner;this.fallback=fallback;}
        }
    }
    private void detail(JSONObject f) {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setClipToPadding(false);
        LinearLayout content = vertical(); scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout hero = new FrameLayout(this); hero.setBackgroundColor(PANEL);
        int w=getResources().getConfiguration().screenWidthDp;
        content.addView(hero,new LinearLayout.LayoutParams(-1,dp(Math.min(260,Math.max(160,w*.40f)))));
        ImageView bg = new ImageView(this); bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hero.addView(bg,new FrameLayout.LayoutParams(-1,-1));
        FilmArtwork.load(this,bg,"",f.optString("backdrop"),f.optString("uri"),true);
        View scrim=new View(this); scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x66000000,0x10000000,BG})); hero.addView(scrim,new FrameLayout.LayoutParams(-1,-1));
        MaterialButton back=(MaterialButton)button("Library",false,() -> {selected=null;render(true);});back.setIconResource(R.drawable.flickbase_back);
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);bp.setMargins(dp(20),dp(16),0,0);hero.addView(back,bp);
        LinearLayout words=vertical(); words.setPadding(dp(24),dp(8),dp(24),dp(14));
        FrameLayout.LayoutParams wp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);hero.addView(words,wp);
        String logo=f.optString("logo");
        if(!logo.isEmpty()) {
            ImageView im=new ImageView(this); im.setScaleType(ImageView.ScaleType.FIT_START);
            words.addView(im,new LinearLayout.LayoutParams(dp(Math.min(w-48,320)),dp(42)));
            FilmArtwork.load(this,im,"",logo,"",true);
        }
        TextView title=label(f.optString("title"),w>600?25:22,TEXT,true); words.addView(title);
        String meta=f.optString("year"); if(!f.optString("edition").isEmpty())meta+=(meta.isEmpty()?"":"  •  ")+f.optString("edition");
        long duration=f.optLong("duration"); if(duration>0)meta+=(meta.isEmpty()?"":"  •  ")+duration/60000+" min";
        if(!meta.isEmpty()) words.addView(label(meta,14,0xffdddddd,false));
        LinearLayout body=vertical();body.setPadding(dp(16),dp(8),dp(16),dp(18));content.addView(body);
        long pos=f.optLong("position");
        boolean resume=pos>5000 && (duration<=0 || duration-pos>30000);
        LinearLayout playrow=row();
        MaterialButton play=(MaterialButton)button(resume?"Resume":"Play",true,() -> play(f,resume?pos:0));play.setIconResource(R.drawable.ic_play_arrow_24dp);
        playrow.addView(play,new LinearLayout.LayoutParams(0,dp(48),1));
        if(resume){LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-2,dp(48));rp.setMarginStart(dp(10));playrow.addView(button("Start over",false,() -> play(f,0)),rp);}
        body.addView(playrow);gap(body,18);
        String overview=f.optString("overview");
        if(!overview.isEmpty()){TextView t=label(overview,16,TEXT,false);t.setLineSpacing(dp(4),1);body.addView(t);gap(body,20);}
        body.addView(label("Film information",18,TEXT,true));gap(body,10);
        body.addView(button("Find film artwork & details",false,() -> searchDialog(f)));
        gap(body,8);body.addView(button("Edit title and edition",false,() -> edit(f)));
        gap(body,8);body.addView(button("Choose a poster",false,() -> pick(ART,"image/*")));
        gap(body,8);body.addView(button(f.optString("subtitle").isEmpty()?"Add subtitle file":"Change subtitle file",false,() -> pick(SUB,"*/*")));
        if(!f.optString("subtitle").isEmpty()){gap(body,8);body.addView(button("Remove external subtitle",false,() -> {f.remove("subtitle");FilmStore.put(this,f);render(false);}));}
        gap(body,8);body.addView(button("Remove from library",false,() -> new MaterialAlertDialogBuilder(this).setTitle("Remove film?").setMessage("The video file will not be deleted.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,i)->{FilmStore.remove(this,f.optString("uri"));selected=null;render(true);}).show()));
        gap(body,16);body.addView(label("Film artwork and metadata: Cinemeta and MetaHub.",12,MUTE,false));
    }
    private void pick(int request,String type) {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(i,request); } catch(Exception e){toast("No document picker available");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(request!=ADD&&request!=ART&&request!=SUB)return;
        try {getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
        catch(SecurityException e){toast("Choose a file from a provider that supports persistent access.");return;}
        if(request==ADD){
            JSONObject film=FilmStore.get(this,uri.toString());
            if(film==null){String file=fileName(uri);film=FilmStore.newFilm(uri,FilmStore.titleFromFile(file),FilmStore.editionFromFile(file));FilmStore.field(film,"yearHint",FilmName.year(file));FilmStore.put(this,film);}
            selected=uri.toString();render(true);
            if(film.optString("imdbId").isEmpty()&&autoAttempted.add(selected))matchFilm(film,film.optString("title"),true);
        }else if(selected!=null){
            JSONObject film=FilmStore.get(this,selected);if(film==null)return;
            FilmStore.field(film,request==ART?"localArt":"subtitle",uri.toString());FilmStore.put(this,film);render(false);
        }
    }
    private String fileName(Uri uri) {
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst())return c.getString(0);
        }catch(Exception ignored){}
        return uri.getLastPathSegment()==null?"Untitled":uri.getLastPathSegment();
    }
    private void play(JSONObject f,long position) {
        Uri uri=Uri.parse(f.optString("uri"));
        Intent i=new Intent(this,PlayerActivity.class).setAction(Intent.ACTION_VIEW).setData(uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.putExtra(FilmStore.EXTRA_FILM_TITLE,f.optString("title"));
        i.putExtra(FilmStore.EXTRA_FILM_POSITION, position);
        if(!f.optString("subtitle").isEmpty())i.putExtra(FilmStore.EXTRA_FILM_SUBTITLE,f.optString("subtitle"));
        startActivity(i);
        overridePendingTransition(R.anim.flickbase_enter,R.anim.flickbase_exit);
    }
    private void edit(JSONObject f) {
        LinearLayout box=vertical();box.setPadding(dp(24),dp(12),dp(24),0);
        EditText title=new EditText(this);title.setSingleLine();title.setHint("Film title");title.setText(f.optString("title"));box.addView(title);
        EditText edition=new EditText(this);edition.setSingleLine();edition.setHint("Edition (optional)");edition.setText(f.optString("edition"));box.addView(edition);
        new MaterialAlertDialogBuilder(this).setTitle("Edit film").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{
            if(!title.getText().toString().trim().isEmpty())FilmStore.field(f,"title",title.getText().toString().trim());
            FilmStore.field(f,"edition",edition.getText().toString().trim());FilmStore.put(this,f);render(false);
        }).show();
    }
    private void openSettings(String page) {
        startActivity(new Intent(this,SettingsActivity.class).putExtra("page",page));
        overridePendingTransition(R.anim.flickbase_enter,R.anim.flickbase_exit);
    }
    private void searchDialog(JSONObject film) {
        EditText name=new EditText(this); name.setSingleLine();name.setText(film.optString("title"));name.selectAll();
        LinearLayout box=vertical();box.setPadding(dp(24),0,dp(24),0);box.addView(name);
        new MaterialAlertDialogBuilder(this).setTitle("Find your film").setView(box).setNegativeButton("Cancel",null)
            .setPositiveButton("Search",(d,i)->matchFilm(film,name.getText().toString().trim(),false)).show();
    }
    private void matchFilm(JSONObject film,String title,boolean automatic) {
        if(title.isEmpty()){searchDialog(film);return;}
        int token=++op;
        showLoading(automatic?"Finding film details":"Searching films");
        FilmArtwork.IO.execute(()->{
            try{
                String year=film.optString("yearHint");
                List<JSONObject> results=FilmMetadata.candidates(title,automatic?year:"");
                JSONObject best=automatic?FilmMetadata.automatic(results,title,year):null;
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing()||token!=op||!film.optString("uri").equals(selected))return;
                    hideLoading();
                    if(best!=null){applyMatch(film,best);return;}
                    if(results.isEmpty()){toast("No matches. Try the movie's name.");searchDialog(film);return;}
                    matches(film,results);
                });
            }catch(Exception e){runOnUiThread(()->{
                if(!isDestroyed()&&!isFinishing()&&token==op){hideLoading();toast("Could not reach film search. Try again or choose a poster.");}
            });}
        });
    }
    private void matches(JSONObject film,List<JSONObject> results) {
        ScrollView scroller=new ScrollView(this);
        LinearLayout list=vertical();list.setPadding(dp(16),dp(4),dp(16),dp(8));scroller.addView(list);
        AlertDialog dialog=new MaterialAlertDialogBuilder(this).setTitle("Choose the correct film").setView(scroller)
            .setNegativeButton("Search again",(d,i)->searchDialog(film)).setNeutralButton("Cancel",null).create();
        for(JSONObject option:results.subList(0,Math.min(results.size(),16))){
            MaterialCardView card=new MaterialCardView(this);card.setRadius(dp(12));card.setCardElevation(0);card.setCardBackgroundColor(PANEL);card.setClickable(true);card.setStrokeWidth(0);
            LinearLayout item=row();item.setPadding(dp(9),dp(8),dp(12),dp(8));card.addView(item,new FrameLayout.LayoutParams(-1,-2));
            ImageView poster=new ImageView(this);poster.setScaleType(ImageView.ScaleType.CENTER_CROP);poster.setBackground(shape(BG,8));poster.setClipToOutline(true);
            item.addView(poster,new LinearLayout.LayoutParams(dp(54),dp(80)));
            FilmArtwork.load(this,poster,"",FilmMetadata.image(option,"poster"),"",false);
            LinearLayout title=vertical();title.setPadding(dp(14),0,0,0);item.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            title.addView(label(FilmMetadata.name(option),16,TEXT,true));title.addView(label(FilmMetadata.year(option),13,MUTE,false));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(6);list.addView(card,cp);
            card.setOnClickListener(v->{dialog.dismiss();applyMatch(film,option);});
        }
        dialog.show();
    }
    private void applyMatch(JSONObject original,JSONObject result) {
        int token=++op;showLoading("Loading film details");FilmArtwork.IO.execute(()->{
            JSONObject resolved=result;
            try{resolved=FilmMetadata.details(result.optString("id"));}catch(Exception ignored){}
            final JSONObject data=resolved;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=op)return;
                hideLoading();JSONObject f=FilmStore.get(this,original.optString("uri"));if(f==null)return;
                FilmStore.field(f,"imdbId",result.optString("id"));String title=FilmMetadata.name(data);
                FilmStore.field(f,"title",title.isEmpty()?FilmMetadata.name(result):title);
                FilmStore.field(f,"overview",data.optString("description",result.optString("description")));
                FilmStore.field(f,"year",FilmMetadata.year(data));FilmStore.field(f,"genres",FilmMetadata.genres(data));
                String poster=FilmMetadata.image(data,"poster");if(poster.isEmpty())poster=FilmMetadata.image(result,"poster");
                FilmStore.field(f,"poster",poster);FilmStore.field(f,"backdrop",FilmMetadata.image(data,"background"));
                FilmStore.field(f,"logo",FilmMetadata.image(data,"logo"));FilmStore.put(this,f);
                render(true);
            });
        });
    }
    private void showLoading(String message){
        hideLoading();LinearLayout content=row();content.setPadding(dp(22),dp(22),dp(22),dp(22));
        CircularProgressIndicator progress=new CircularProgressIndicator(this);progress.setIndeterminate(true);
        content.addView(progress,new LinearLayout.LayoutParams(dp(36),dp(36)));
        TextView label=label(message,15,TEXT,false);label.setPadding(dp(16),0,0,0);content.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        loading=new MaterialAlertDialogBuilder(this).setView(content).setNegativeButton("Cancel",(d,i)->op++).create();
        loading.setOnCancelListener(d->op++);loading.show();
    }
    private void hideLoading(){if(loading!=null){loading.dismiss();loading=null;}}
    @Override protected void onDestroy(){hideLoading();super.onDestroy();}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
}
