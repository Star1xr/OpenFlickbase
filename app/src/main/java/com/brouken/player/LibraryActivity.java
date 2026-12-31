package com.brouken.player;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.transition.MaterialSharedAxis;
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
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONObject;
import java.util.List;

public final class LibraryActivity extends AppCompatActivity {
    private static final int BG = 0xff111216, PANEL = 0xff25272d, TEXT = 0xffededf1, MUTE = 0xffaeb0ba, ACCENT = 0xffc5d6ff;
    private static final int ADD = 901, ART = 902, SUB = 903;
    private String selected;
    private LinearLayout root;
    private FrameLayout scene;
    private DrawerLayout drawer;
    private int filter = 0;
    private int op = 0;
    private final java.util.Set<String> autoAttempted = new java.util.HashSet<>();

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if (saved != null) { selected = saved.getString("selected"); filter = saved.getInt("filter"); }
        drawer = new DrawerLayout(this);
        scene = new FrameLayout(this); scene.setBackgroundColor(BG);
        drawer.addView(scene, new DrawerLayout.LayoutParams(-1,-1));
        NavigationView navigation = new NavigationView(this);
        navigation.setBackgroundColor(PANEL);
        DrawerLayout.LayoutParams navParams = new DrawerLayout.LayoutParams(dp(Math.min(300,getResources().getConfiguration().screenWidthDp-48)),-1,Gravity.START);
        drawer.addView(navigation,navParams);
        LinearLayout navHeader=vertical(); navHeader.setPadding(dp(20),dp(24),dp(20),dp(16));
        navHeader.addView(label("OpenFlickbase",20,TEXT,true));
        navHeader.addView(label("Your cinema",12,MUTE,false)); navigation.addHeaderView(navHeader);
        navigation.getMenu().add(0,1,0,"Library").setIcon(R.drawable.flickbase_library);
        navigation.getMenu().add(0,2,1,"Continue watching").setIcon(R.drawable.ic_play_arrow_24dp);
        navigation.getMenu().add(0,3,2,"Recently played").setIcon(R.drawable.flickbase_history);
        navigation.getMenu().add(0,4,3,"Settings").setIcon(R.drawable.flickbase_settings);
        navigation.getMenu().add(0,5,4,"Subtitle appearance").setIcon(R.drawable.flickbase_subtitles);
        navigation.getMenu().add(0,6,5,"About").setIcon(R.drawable.flickbase_info);
        navigation.setNavigationItemSelectedListener(item -> {
            int id=item.getItemId(); drawer.closeDrawer(Gravity.START);
            if(id<=3){selected=null;filter=id-1;render(true);}
            else openSettings(id==5?"subtitles":id==6?"about":"settings");
            return true;
        });
        setContentView(drawer);
    }
    @Override protected void onResume() { super.onResume(); render(false); }
    @Override protected void onSaveInstanceState(Bundle out) { out.putString("selected", selected); out.putInt("filter", filter); super.onSaveInstanceState(out); }
    @Override public void onBackPressed() {
        if(drawer.isDrawerOpen(Gravity.START)){drawer.closeDrawer(Gravity.START);} else if (selected != null) { selected = null; render(true); } else super.onBackPressed();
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
        t.setText(text);t.setTextSize(13);t.setTextColor(primary ? BG : TEXT);t.setAllCaps(false);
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
        if (animate && scene.getChildCount() > 0) {
            MaterialSharedAxis motion = new MaterialSharedAxis(MaterialSharedAxis.X, selected != null);
            motion.setDuration(250L);
            TransitionManager.beginDelayedTransition(scene, motion);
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
    }
    private void library() {
        MaterialToolbar toolbar=new MaterialToolbar(this);
        toolbar.setTitle("OpenFlickbase"); toolbar.setTitleTextColor(TEXT);
        toolbar.setNavigationIcon(R.drawable.flickbase_menu);
        toolbar.setNavigationContentDescription("Open navigation");
        toolbar.setNavigationOnClickListener(v -> drawer.openDrawer(Gravity.START));
        toolbar.getMenu().add("Add film").setIcon(R.drawable.flickbase_add)
                .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.setOnMenuItemClickListener(item->{pick(ADD,"video/*");return true;});
        root.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(56)));
        List<JSONObject> allFilms = FilmStore.list(this);
        JSONObject latest=null;
        for(JSONObject f:allFilms){
            long p=f.optLong("position"),d=f.optLong("duration");
            if(p>5000&&d-p>30000&&(latest==null||f.optLong("watchedAt")>latest.optLong("watchedAt")))latest=f;
        }
        if(latest!=null && filter==0 && getResources().getConfiguration().screenHeightDp>360) featured(latest);
        List<JSONObject> films=new java.util.ArrayList<>(allFilms);
        if(filter==1) films.removeIf(f->f.optLong("position")<=5000||f.optLong("duration")-f.optLong("position")<=30000);
        if(filter==2) films.sort((a,b)->Long.compare(b.optLong("watchedAt"),a.optLong("watchedAt")));
        TextView heading = label("Your library",20,TEXT,true); heading.setPadding(dp(16),dp(6),dp(16),dp(2)); root.addView(heading);
        TextView count = label(films.size() + (films.size()==1 ? " film" : " films"),12,MUTE,false);
        count.setPadding(dp(16),0,dp(16),dp(4)); root.addView(count);
        if(!allFilms.isEmpty()){
            ChipGroup tabs=new ChipGroup(this);tabs.setSingleSelection(true);tabs.setSelectionRequired(true);tabs.setChipSpacingHorizontal(dp(8));
            tabs.setPadding(dp(12),0,dp(12),dp(4));
            String[] labels={"All films","Continue","Last played"};
            for(int i=0;i<labels.length;i++){final int value=i;Chip chip=new Chip(this);chip.setId(View.generateViewId());chip.setText(labels[i]);chip.setCheckable(true);chip.setChecked(i==filter);chip.setOnClickListener(v->{filter=value;render(true);});tabs.addView(chip);}
            root.addView(tabs);
        }
        if (films.isEmpty()) {
            LinearLayout empty = vertical(); empty.setGravity(Gravity.CENTER); empty.setPadding(dp(28),dp(24),dp(28),dp(24));
            TextView icon = label("▸",56,ACCENT,true); icon.setGravity(Gravity.CENTER); empty.addView(icon);
            TextView title = label(allFilms.isEmpty()?"Your films belong here.":"Nothing to resume",22,TEXT,true); title.setGravity(Gravity.CENTER); empty.addView(title); gap(empty,10);
            TextView copy = label(allFilms.isEmpty()?"Add a video from your device. Your files stay where they are.":"Your progress appears here after watching a film.",15,MUTE,false); copy.setGravity(Gravity.CENTER); empty.addView(copy); gap(empty,24);
            empty.addView(button(allFilms.isEmpty()?"+ Add your first film":"Show all films",true,() -> {if(allFilms.isEmpty())pick(ADD,"video/*");else{filter=0;render(true);}}));
            root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
            return;
        }
        RecyclerView grid = new RecyclerView(this);
        int width = getResources().getConfiguration().screenWidthDp;
        int columns = Math.max(2, Math.min(10, (width-24)/124));
        grid.setLayoutManager(new GridLayoutManager(this,columns)); grid.setClipToPadding(false);
        grid.setPadding(dp(10),dp(3),dp(10),dp(16));
        grid.setAdapter(new Cards(films, columns));
        root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void featured(JSONObject movie) {
        MaterialCardView container=new MaterialCardView(this);
        container.setRadius(dp(16));container.setCardElevation(0);container.setStrokeWidth(0);
        container.setCardBackgroundColor(PANEL);container.setClickable(true);
        container.setOnClickListener(v->play(movie,movie.optLong("position")));
        LinearLayout content=row();content.setPadding(dp(8),dp(6),dp(8),dp(6));
        container.addView(content,new FrameLayout.LayoutParams(-1,-1));
        ImageView artwork=new ImageView(this);artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        artwork.setBackground(shape(BG,10));artwork.setClipToOutline(true);
        content.addView(artwork,new LinearLayout.LayoutParams(dp(46),-1));
        FilmArtwork.load(this,artwork,movie.optString("localArt"),movie.optString("poster"),movie.optString("uri"),false);
        LinearLayout words=vertical();words.setPadding(dp(12),0,dp(8),0);
        content.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        words.addView(label("Continue watching",11,ACCENT,true));
        TextView title=label(movie.optString("title"),14,TEXT,true);title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);words.addView(title);
        LinearProgressIndicator progress=new LinearProgressIndicator(this);
        progress.setTrackThickness(dp(3));progress.setTrackCornerRadius(dp(2));progress.setIndicatorColor(ACCENT);
        progress.setMax(1000);progress.setProgressCompat((int)(1000*Math.min(1d,movie.optLong("position")/(double)Math.max(1,movie.optLong("duration")))),false);
        LinearLayout.LayoutParams pr=new LinearLayout.LayoutParams(-1,dp(6));pr.topMargin=dp(4);words.addView(progress,pr);
        android.widget.ImageButton resume=new android.widget.ImageButton(this);
        resume.setImageResource(R.drawable.ic_play_arrow_24dp);resume.setColorFilter(BG);resume.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44000000),shape(ACCENT,24),null));
        resume.setContentDescription("Resume "+movie.optString("title"));resume.setOnClickListener(v->play(movie,movie.optLong("position")));
        content.addView(resume,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(76));hp.setMargins(dp(14),dp(4),dp(14),dp(6));root.addView(container,hp);
    }
    private class Cards extends RecyclerView.Adapter<Cards.Holder> {
        final List<JSONObject> films; final int cols;
        Cards(List<JSONObject> f,int c){films=f;cols=c;}
        @Override public Holder onCreateViewHolder(ViewGroup parent,int type) {
            MaterialCardView frame=new MaterialCardView(LibraryActivity.this);
            RecyclerView.LayoutParams fp=new RecyclerView.LayoutParams(-1,-2);fp.setMargins(dp(5),dp(5),dp(5),dp(8));frame.setLayoutParams(fp);
            frame.setRadius(dp(12));frame.setCardBackgroundColor(PANEL);frame.setCardElevation(0);frame.setStrokeWidth(dp(1));frame.setStrokeColor(0xff353842);
            frame.setClickable(true);frame.setFocusable(true);
            LinearLayout card = vertical(); card.setPadding(dp(4),dp(4),dp(4),dp(8));
            frame.addView(card,new FrameLayout.LayoutParams(-1,-2));
            FrameLayout poster = new FrameLayout(LibraryActivity.this); poster.setBackground(shape(PANEL,12)); poster.setClipToOutline(true);
            ImageView image = new ImageView(LibraryActivity.this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.addView(image,new FrameLayout.LayoutParams(-1,-1));
            TextView fallback = label("▶",26,ACCENT,true); fallback.setGravity(Gravity.CENTER);
            poster.addView(fallback,new FrameLayout.LayoutParams(-1,-1));
            // Place the placeholder behind the art.
            fallback.bringToFront(); image.bringToFront();
            TextView badge = label("",11,TEXT,true); badge.setPadding(dp(7),dp(4),dp(7),dp(4)); badge.setBackground(shape(0xc8101114,5));
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START); bp.setMargins(dp(6),0,0,dp(6)); poster.addView(badge,bp);
            int width = getResources().getConfiguration().screenWidthDp - 20;
            card.addView(poster,new LinearLayout.LayoutParams(-1,dp((width/(float)cols-18)*1.50f)));
            TextView title = label("",13,TEXT,true); title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(9); card.addView(title,tp);
            TextView sub = label("",12,MUTE,false); card.addView(sub);
            FrameLayout track = new FrameLayout(LibraryActivity.this); track.setBackground(shape(0xff33353b,2));
            View bar = new View(LibraryActivity.this); bar.setBackground(shape(ACCENT,2)); track.addView(bar,new FrameLayout.LayoutParams(0,-1));
            LinearLayout.LayoutParams pr = new LinearLayout.LayoutParams(-1,dp(3)); pr.topMargin=dp(8); card.addView(track,pr);
            return new Holder(frame,image,badge,title,sub,track,bar);
        }
        @Override public void onBindViewHolder(Holder h,int pos) {
            JSONObject f = films.get(pos);
            h.title.setText(f.optString("title")); h.sub.setText(f.optString("year",""));
            String ed=f.optString("edition"); h.badge.setText(ed); h.badge.setVisibility(ed.isEmpty()?View.GONE:View.VISIBLE);
            FilmArtwork.load(LibraryActivity.this,h.image,f.optString("localArt"),f.optString("poster"),f.optString("uri"),false);
            long duration=f.optLong("duration"), position=f.optLong("position");
            h.track.setVisibility(duration>0 && position>0? View.VISIBLE:View.INVISIBLE);
            h.track.post(() -> {
                if (h.getBindingAdapterPosition()!=pos) return;
                FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)h.bar.getLayoutParams();
                p.width=duration<=0?0:(int)(h.track.getWidth()*Math.min(1f,position/(float)duration)); h.bar.setLayoutParams(p);
            });
            h.itemView.animate().cancel(); h.itemView.setAlpha(.65f);h.itemView.setTranslationY(dp(10));
            h.itemView.animate().setStartDelay(Math.min(pos%cols,5)*20L).alpha(1f).translationY(0).setDuration(220).start();
            h.itemView.setOnClickListener(v -> {selected=f.optString("uri"); render(true); if(f.optString("imdbId").isEmpty() && f.optString("localArt").isEmpty() && autoAttempted.add(selected)) matchFilm(f,f.optString("title"),true);});
        }
        @Override public int getItemCount(){return films.size();}
        class Holder extends RecyclerView.ViewHolder {
            final ImageView image; final TextView badge,title,sub; final FrameLayout track; final View bar;
            Holder(View v,ImageView i,TextView b,TextView t,TextView s,FrameLayout track,View bar){super(v);image=i;badge=b;title=t;sub=s;this.track=track;this.bar=bar;}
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
        TextView back=button("‹  Library",false,() -> {selected=null;render(true);});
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
        TextView play=button(resume?"▶  Resume":"▶  Play",true,() -> play(f,resume?pos:0));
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
        toast(automatic?"Matching title and artwork…":"Searching for films…");
        FilmArtwork.IO.execute(()->{
            try{
                String year=film.optString("yearHint");
                List<JSONObject> results=FilmMetadata.candidates(title,automatic?year:"");
                JSONObject best=automatic?FilmMetadata.automatic(results,title,year):null;
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing()||token!=op||!film.optString("uri").equals(selected))return;
                    if(best!=null){applyMatch(film,best);return;}
                    if(results.isEmpty()){toast("No matches. Try the movie's name.");searchDialog(film);return;}
                    matches(film,results);
                });
            }catch(Exception e){runOnUiThread(()->{
                if(!isDestroyed()&&!isFinishing()&&token==op)toast("Film search unavailable. Try again or add a local poster.");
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
        int token=++op; FilmArtwork.IO.execute(()->{
            JSONObject resolved=result;
            try{resolved=FilmMetadata.details(result.optString("id"));}catch(Exception ignored){}
            final JSONObject data=resolved;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=op)return;
                JSONObject f=FilmStore.get(this,original.optString("uri"));if(f==null)return;
                FilmStore.field(f,"imdbId",result.optString("id"));String title=FilmMetadata.name(data);
                FilmStore.field(f,"title",title.isEmpty()?FilmMetadata.name(result):title);
                FilmStore.field(f,"overview",data.optString("description",result.optString("description")));
                FilmStore.field(f,"year",FilmMetadata.year(data));
                String poster=FilmMetadata.image(data,"poster");if(poster.isEmpty())poster=FilmMetadata.image(result,"poster");
                FilmStore.field(f,"poster",poster);FilmStore.field(f,"backdrop",FilmMetadata.image(data,"background"));
                FilmStore.field(f,"logo",FilmMetadata.image(data,"logo"));FilmStore.put(this,f);
                render(true);toast("Artwork matched: "+f.optString("title"));
            });
        });
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
}
