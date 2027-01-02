package com.brouken.player;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.progressindicator.CircularProgressIndicator;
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
    private static final int ADD = 901, ART = 902, SUB = 903, FOLDER = 904, REPLACE = 905;
    private static final String SCAN_FOLDER="scanFolder", SCAN_DEFERRED="scanFolderDeferred";
    private final java.util.concurrent.ExecutorService scanExecutor=java.util.concurrent.Executors.newFixedThreadPool(2);
    private final java.util.Set<String> unavailableFiles=new java.util.HashSet<>();
    private final java.util.Set<String> scannedMetadataAttempted=new java.util.HashSet<>();
    private java.util.concurrent.Future<?> scanTask;
    private int scanToken;
    private boolean foreground,setupShown,checkingPlay;
    private RecyclerView filmGrid;
    private String selected,pickerUri;
    private String lastRenderedSelected;
    private String lastRenderedGenre;
    private int lastRenderedSort=-1;
    private LinearLayout root;
    private FrameLayout filmContent;
    private TextView filmCount;
    private ChipGroup genreTabs;
    private boolean screenTransition,pendingRender,pendingAnimate;
    private boolean initialRender;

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
        if (saved != null) { selected = saved.getString("selected"); pickerUri=saved.getString("pickerUri"); genre=saved.getString("genre","");sort=saved.getInt("sort",0);setupShown=saved.getBoolean("setupShown"); }
        drawer = new DrawerLayout(this);
        scene = new FrameLayout(this); scene.setBackgroundColor(BG);
        drawer.addView(scene, new DrawerLayout.LayoutParams(-1,-1));
        // A real drawer child, not an outlined NavigationView. The latter can
        // clip its own menu away on older Android implementations.
        FrameLayout navigation=new FrameLayout(this);
        GradientDrawable drawerShape=shape(PANEL,0);float radius=dp(26);
        drawerShape.setCornerRadii(new float[]{0,0,radius,radius,radius,radius,0,0});navigation.setBackground(drawerShape);
        navigation.setElevation(dp(12));navigation.setClickable(true);
        DrawerLayout.LayoutParams navParams=new DrawerLayout.LayoutParams(dp(Math.min(300,Math.max(220,getResources().getConfiguration().screenWidthDp*.53f))),-1,Gravity.START);
        drawer.addView(navigation,navParams);drawer.setScrimColor(0x66000000);
        ScrollView menuScroll=new ScrollView(this);menuScroll.setFillViewport(false);
        navigation.addView(menuScroll,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout menu=vertical();menu.setPadding(dp(10),dp(24),dp(10),dp(20));menuScroll.addView(menu);
        TextView name=label("OpenFlickbase",20,TEXT,true);name.setPadding(dp(14),dp(10),dp(10),dp(18));menu.addView(name);
        drawerRow(menu,"Library",R.drawable.flickbase_library,()->{selected=null;genre="";render(true);});
        drawerRow(menu,"Scan folder",R.drawable.flickbase_library,()->folderMenu());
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
    @Override protected void onResume() {
        super.onResume();foreground=true;render(false);scanLibrary(false);
        if(scanFolder().isEmpty()&&!setupShown&&!FlickTheme.prefs(this).getBoolean(SCAN_DEFERRED,false)){
            setupShown=true;
            showDialog(new MaterialAlertDialogBuilder(this).setTitle("Choose your film folder")
                .setMessage("OpenFlickbase can find films in a folder whenever you open the app. You can still add films one at a time.")
                .setPositiveButton("Choose folder",(d,i)->chooseFolder())
                .setNeutralButton("Remind me next launch",null)
                .setNegativeButton("Do it later",(d,i)->{FlickTheme.prefs(this).edit().putBoolean(SCAN_DEFERRED,true).apply();toast("You can set this up under Scan folder.");}));
        }
    }
    @Override protected void onPause(){foreground=false;super.onPause();}
    private String scanFolder(){return FlickTheme.prefs(this).getString(SCAN_FOLDER,"");}
    private void chooseFolder(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(i,FOLDER);}catch(RuntimeException e){toast("No folder picker available");}
    }
    private void folderMenu(){
        String folder=scanFolder();
        if(folder.isEmpty()){
            showDialog(new MaterialAlertDialogBuilder(this).setTitle("Scan folder")
                .setMessage("Choose a folder to automatically find films each time you open OpenFlickbase.")
                .setPositiveButton("Choose folder",(d,i)->chooseFolder()).setNegativeButton("Cancel",null));
            return;
        }
        showDialog(new MaterialAlertDialogBuilder(this).setTitle("Film folder")
            .setMessage("Films in the selected folder and its subfolders are scanned automatically.")
            .setItems(new String[]{"Scan now","Change folder","Stop scanning"},(d,i)->{
                if(i==0)scanLibrary(true);
                else if(i==1)chooseFolder();
                else{FlickTheme.prefs(this).edit().remove(SCAN_FOLDER).putBoolean(SCAN_DEFERRED,true).apply();
                    scanToken++;if(scanTask!=null)scanTask.cancel(true);toast("Folder scanning stopped. Your library is unchanged.");}
            }).setNegativeButton("Cancel",null));
    }
    private void scanLibrary(boolean manual){
        if(!foreground||isFinishing()||isDestroyed())return;
        final String folder=scanFolder();
        final List<JSONObject> snapshot=FilmStore.list(this);
        final int token=++scanToken;
        if(scanTask!=null)scanTask.cancel(true);
        if(manual)toast("Scanning films...");
        android.content.Context app=getApplicationContext();
        scanTask=scanExecutor.submit(()->{
            FilmFiles.Scan scan=FilmFiles.scan(app,folder);
            if(Thread.currentThread().isInterrupted())return;
            java.util.Map<String,FilmFiles.Status> status=new java.util.HashMap<>();
            java.util.Map<String,FilmIdentity> identities=new java.util.HashMap<>();
            for(JSONObject f:snapshot){
                if(Thread.currentThread().isInterrupted())return;
                String uri=f.optString("uri");
                FilmIdentity fresh=FilmFiles.describe(app,uri,f.optString("fileName"),f.optLong("fileSize",-1));
                fresh=new FilmIdentity(uri,fresh.path.isEmpty()?f.optString("filePath"):fresh.path,fresh.media.isEmpty()?f.optString("mediaIdentity"):fresh.media,fresh.name,fresh.size);
                status.put(uri,FilmFiles.probe(app,uri,fresh));identities.put(uri,fresh);
            }
            runOnUiThread(()->{
                if(token!=scanToken||!foreground||isDestroyed()||isFinishing())return;
                FilmStore.Changes changes=FilmStore.reconcile(this,folder,scan,status,identities);
                boolean changed=!unavailableFiles.equals(changes.unavailable)||!changes.added.isEmpty()||!changes.removed.isEmpty()||!changes.relinked.isEmpty()||changes.duplicates>0;
                if(selected!=null&&changes.relinked.containsKey(selected))selected=changes.relinked.get(selected);
                unavailableFiles.clear();unavailableFiles.addAll(changes.unavailable);
                if(!changes.removed.isEmpty())removedFilms(changes.removed);
                else if(changed)render(false);
                if(!changes.added.isEmpty()){
                    toast(changes.added.size()==1?"1 film added":changes.added.size()+" films added");
                    // Metadata lookup is queued below, including previously unresolved scanned films.
                }else if(changes.duplicates>0)toast(changes.duplicates==1?"Duplicate film merged":"Duplicate films merged");
                else if(manual)toast(scan.complete?"Scan complete":"Some files could not be scanned");
                else if(!scan.complete&&!folder.isEmpty())toast("Film folder is unavailable. Your library was kept.");
                List<JSONObject> unresolved=new java.util.ArrayList<>();
                for(JSONObject film:FilmStore.list(this)){
                    String uri=film.optString("uri");
                    if(!film.optString("scanFolder").isEmpty()&&film.optString("imdbId").isEmpty()&&film.optString("localArt").isEmpty()&&!unavailableFiles.contains(uri)&&scannedMetadataAttempted.add(uri))unresolved.add(film);
                }
                if(!unresolved.isEmpty())resolveScannedFilms(unresolved);
            });
        });
    }
    private void removedFilms(List<JSONObject> movies){removedFilms(movies,false);}
    private void removedFilms(List<JSONObject> movies,boolean manual){
        if(movies.isEmpty())return;
        java.util.Set<String> keys=new java.util.HashSet<>();
        for(JSONObject f:movies)keys.add(f.optString("uri"));
        if(selected!=null&&keys.contains(selected)){selected=null;op++;hideLoading();}
        Runnable finish=()->{if(foreground&&!isDestroyed()&&!isFinishing()){render(false);toast(manual?"Film removed from library.":movies.size()==1?movies.get(0).optString("title")+": file no longer accessible. Removed from library.":movies.size()+" films removed: files no longer accessible.");}};
        if(filmGrid!=null&&selected==null&&FlickMotion.enabled(FlickTheme.motion(this))){
            RecyclerView grid=filmGrid;
            int[] pending={1};
            Runnable ended=()->{if(--pending[0]==0)finish.run();};
            for(int i=0;i<grid.getChildCount();i++){
                View child=grid.getChildAt(i);
                Object tag=child.getTag();
                if(tag instanceof String&&keys.contains(tag)){
                    ++pending[0];if(!FilmDust.animate(scene,child,ended))--pending[0];
                }
            }
            ended.run();
        }else finish.run();

    }
    private void resolveScannedFilms(List<JSONObject> added){
        // Only confident matches are applied automatically. Ambiguous titles use the existing manual search.
        FilmArtwork.IO.execute(()->{
            for(JSONObject seed:added){
                String uri=seed.optString("uri"),title=seed.optString("title"),year=seed.optString("yearHint");
                if(title.isEmpty())continue;
                try{
                    JSONObject best=FilmMetadata.automatic(FilmMetadata.candidates(title,year),title,year);
                    if(best==null)continue;
                    JSONObject resolved=best;
                    try{resolved=FilmMetadata.details(best.optString("id"));}catch(Exception ignored){}
                    final JSONObject data=resolved;
                    runOnUiThread(()->{
                        if(isDestroyed()||isFinishing())return;
                        JSONObject current=FilmStore.get(this,uri);
                        if(current==null||!title.equals(current.optString("title"))||!current.optString("imdbId").isEmpty())return;
                        applyFilmMetadata(current,best,data);FilmStore.put(this,current);
                        if(foreground&&(selected==null||uri.equals(selected)))render(false);
                    });
                }catch(Exception ignored){}
            }
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) { out.putString("selected", selected);out.putString("pickerUri",pickerUri); out.putString("genre",genre);out.putInt("sort",sort);out.putBoolean("setupShown",setupShown); super.onSaveInstanceState(out); }
    @Override public void onBackPressed() {
        if(drawer.isDrawerOpen(Gravity.START)){drawer.closeDrawer(Gravity.START);} else if (selected != null) { selected = null; render(true); } else super.onBackPressed();
    }

    private void drawerRow(LinearLayout menu,String text,int icon,Runnable action){
        MaterialButton row=(MaterialButton)button(text,false,()->{
            if(!drawer.isDrawerVisible(Gravity.START)){action.run();return;}
            DrawerLayout.SimpleDrawerListener listener=new DrawerLayout.SimpleDrawerListener(){
                @Override public void onDrawerClosed(View view){drawer.removeDrawerListener(this);action.run();}
            };
            drawer.addDrawerListener(listener);drawer.closeDrawer(Gravity.START);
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
        if(isFinishing()||isDestroyed())return;
        if(screenTransition){pendingRender=true;pendingAnimate|=animate;return;}
        JSONObject film=selected==null?null:FilmStore.get(this,selected);
        if(film==null)selected=null;
        int mode=FlickTheme.motion(this);
        boolean screenChanged=initialRender&&!java.util.Objects.equals(lastRenderedSelected,selected);
        boolean filterChanged=initialRender&&selected==null&&lastRenderedSelected==null
            &&(!java.util.Objects.equals(lastRenderedGenre,genre)||lastRenderedSort!=sort);
        if(filterChanged&&filmContent!=null){
            lastRenderedGenre=genre;lastRenderedSort=sort;
            updateFilmContent(animate);return;
        }
        if(animate&&screenChanged&&root!=null&&FlickMotion.enabled(mode)){
            screenTransition=true;
            final int direction=selected!=null?1:-1;
            final View outgoing=root;
            buildScreen(true);
            final View incoming=root;
            // Overlap both screens instead of removing one halfway through a transition.
            pendingRender=false;pendingAnimate=false;
            outgoing.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            FlickMotion.exit(outgoing,mode,direction,()->scene.removeView(outgoing));
            FlickMotion.enterScreen(incoming,mode,direction,()->{
                scene.removeView(outgoing);
                screenTransition=false;
                boolean again=pendingRender,move=pendingAnimate;pendingRender=false;pendingAnimate=false;
                if(again)render(move);
            });
            return;
        }
        buildScreen();
    }
    private void buildScreen(){buildScreen(false);}
    private void buildScreen(boolean retainOutgoing){
        JSONObject film=selected==null?null:FilmStore.get(this,selected);
        if(film==null)selected=null;
        root=vertical();root.setBackgroundColor(BG);
        filmContent=null;filmCount=null;genreTabs=null;filmGrid=null;
        lastRenderedSelected=selected;lastRenderedGenre=genre;lastRenderedSort=sort;initialRender=true;
        if(!retainOutgoing)scene.removeAllViews();scene.addView(root,new FrameLayout.LayoutParams(-1,-1));
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
        if(selected==null)library();else detail(film);
    }
    private void library() {
        MaterialToolbar toolbar=new MaterialToolbar(this);
        toolbar.setTitle("OpenFlickbase"); toolbar.setTitleTextColor(TEXT);
        toolbar.setNavigationIcon(R.drawable.flickbase_menu);
        toolbar.setNavigationContentDescription("Open navigation");
        toolbar.setNavigationOnClickListener(v -> drawer.openDrawer(Gravity.START,true));
        toolbar.getMenu().add(0,11,0,"Sort").setIcon(R.drawable.flickbase_sort).setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.getMenu().add(0,12,1,"Appearance").setIcon(R.drawable.flickbase_palette).setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.setNavigationIconTint(TEXT);
        for(int i=0;i<toolbar.getMenu().size();i++)toolbar.getMenu().getItem(i).getIcon().setTint(TEXT);
        toolbar.setOnMenuItemClickListener(item->{if(item.getItemId()==11)sortDialog();else if(item.getItemId()==12)FlickDialogs.theme(this);return true;});
        root.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(56)));
        List<JSONObject> allFilms=FilmStore.list(this);
        refreshGenres(allFilms);
        java.util.TreeSet<String> genres=new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(JSONObject f:allFilms)genres.addAll(FilmMetadata.genreList(f));
        if(!genre.isEmpty()&&!genres.contains(genre))genre="";
        LinearLayout section=row();section.setPadding(dp(20),dp(6),dp(20),dp(8));
        TextView heading=label("Library",24,TEXT,true);section.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        filmCount=label("",13,MUTE,false);section.addView(filmCount);
        root.addView(section);
        if(!genres.isEmpty()){
            android.widget.HorizontalScrollView strip=new android.widget.HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
            ChipGroup tabs=new ChipGroup(this);genreTabs=tabs;tabs.setSingleSelection(true);tabs.setSelectionRequired(true);tabs.setSingleLine(true);
            tabs.setPadding(dp(12),0,dp(12),dp(4));java.util.List<String> names=new java.util.ArrayList<>();names.add("");names.addAll(genres);
            for(String name:names){Chip chip=new Chip(this);chip.setId(View.generateViewId());chip.setText(name.isEmpty()?"All genres":name);chip.setTag(name);chip.setCheckable(true);tabs.addView(chip);chip.setChecked(name.equals(genre));chip.setOnClickListener(v->{if(!genre.equals(name)){genre=name;render(true);}});}
            strip.addView(tabs);root.addView(strip);
        }
        filmContent=new FrameLayout(this);
        root.addView(filmContent,new LinearLayout.LayoutParams(-1,0,1));
        updateFilmContent(false);
    }
    private void updateFilmContent(boolean animate){
        List<JSONObject> allFilms=FilmStore.list(this);
        List<JSONObject> films=new java.util.ArrayList<>(allFilms);
        if(!genre.isEmpty())films.removeIf(f->!FilmMetadata.genreList(f).contains(genre));
        if(sort==1)films.sort((a,b)->a.optString("title").compareToIgnoreCase(b.optString("title")));
        if(sort==2)films.sort((a,b)->b.optString("title").compareToIgnoreCase(a.optString("title")));
        if(sort==3)films.sort((a,b)->b.optString("year").compareTo(a.optString("year")));
        if(sort==4)films.sort((a,b)->a.optString("year","9999").compareTo(b.optString("year","9999")));
        filmCount.setText(films.size()+(films.size()==1?" film":" films"));
        if(genreTabs!=null)for(int i=0;i<genreTabs.getChildCount();i++){
            Chip chip=(Chip)genreTabs.getChildAt(i);
            if(genre.equals(chip.getTag()))genreTabs.check(chip.getId());
        }
        filmContent.removeAllViews();filmGrid=null;
        if(films.isEmpty()){
            LinearLayout empty=vertical();empty.setGravity(Gravity.CENTER);empty.setPadding(dp(24),dp(16),dp(24),dp(16));
            ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.flickbase_library);icon.setColorFilter(ACCENT);empty.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));
            gap(empty,12);TextView title=label(allFilms.isEmpty()?"No films yet":"No films in this category",18,TEXT,true);title.setGravity(Gravity.CENTER);empty.addView(title);
            TextView copy=label(allFilms.isEmpty()?"Add a film from your device to get started.":"Choose another genre.",14,MUTE,false);copy.setGravity(Gravity.CENTER);empty.addView(copy);gap(empty,18);
            MaterialButton add=(MaterialButton)button(allFilms.isEmpty()?"Add film":"Clear filter",true,()->{if(allFilms.isEmpty())pick(ADD,"video/*");else{genre="";render(true);}});add.setIconResource(R.drawable.flickbase_add);empty.addView(add);
            filmContent.addView(empty,new FrameLayout.LayoutParams(-1,-1));if(animate)FlickMotion.enter(empty,FlickTheme.motion(this));return;
        }
        RecyclerView grid = new RecyclerView(this);filmGrid=grid;
        int width = getResources().getConfiguration().screenWidthDp;
        int columns = Math.max(2, Math.min(4, (width-24)/235));
        grid.setLayoutManager(new GridLayoutManager(this,columns)); grid.setClipToPadding(false);
        grid.setPadding(dp(12),dp(5),dp(12),dp(88));
        grid.setAdapter(new Cards(films, columns));
        FrameLayout libraryGrid=new FrameLayout(this);libraryGrid.addView(grid,new FrameLayout.LayoutParams(-1,-1));
        ExtendedFloatingActionButton add=new ExtendedFloatingActionButton(this);add.setText("Add film");add.setIconResource(R.drawable.flickbase_add);
        add.setBackgroundTintList(ColorStateList.valueOf(ACCENT));add.setTextColor(ON_ACCENT);add.setIconTint(ColorStateList.valueOf(ON_ACCENT));
        add.setOnClickListener(v->pick(ADD,"video/*"));
        FrameLayout.LayoutParams fab=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);fab.setMargins(dp(16),0,dp(20),dp(16));libraryGrid.addView(add,fab);
        filmContent.addView(libraryGrid,new FrameLayout.LayoutParams(-1,-1));
        if(animate)FlickMotion.enter(grid,FlickTheme.motion(this));
    }
    private void sortDialog(){
        String[] choices={"Date added","Title A–Z","Title Z–A","Year, newest first","Year, oldest first"};
        showDialog(new MaterialAlertDialogBuilder(this).setTitle("Sort films").setSingleChoiceItems(choices,sort,(d,i)->{sort=i;FlickTheme.prefs(this).edit().putInt("flickSort",i).apply();d.dismiss();render(true);}).setNegativeButton("Cancel",null));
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
    private TextView posterBadge(){
        TextView badge=label("",11,Color.WHITE,true);
        badge.setSingleLine(true);badge.setEllipsize(TextUtils.TruncateAt.END);
        badge.setPadding(dp(7),dp(4),dp(7),dp(4));badge.setBackground(shape(0xdd101114,5));
        return badge;
    }
    private class Cards extends RecyclerView.Adapter<Cards.Holder> {
        final List<JSONObject> films; final int cols;
        Cards(List<JSONObject> f,int c){films=f;cols=c;}
        @Override public Holder onCreateViewHolder(ViewGroup parent,int type) {
            MaterialCardView frame=new MaterialCardView(LibraryActivity.this);
            RecyclerView.LayoutParams fp=new RecyclerView.LayoutParams(-1,-2);fp.setMargins(dp(6),dp(6),dp(6),dp(10));frame.setLayoutParams(fp);
            frame.setRadius(dp(7));frame.setCardBackgroundColor(PANEL);frame.setCardElevation(0);frame.setStrokeWidth(0);frame.setRippleColor(ColorStateList.valueOf((ACCENT&0x00ffffff)|0x33000000));
            frame.setClickable(true);frame.setFocusable(true);
            LinearLayout card = vertical(); card.setPadding(0,0,0,dp(10));
            frame.addView(card,new FrameLayout.LayoutParams(-1,-2));
            FrameLayout poster = new FrameLayout(LibraryActivity.this); poster.setBackgroundColor(PANEL);
            ImageView image = new ImageView(LibraryActivity.this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.addView(image,new FrameLayout.LayoutParams(-1,-1));
            ImageView fallback=new ImageView(LibraryActivity.this);fallback.setImageResource(R.drawable.flickbase_library);fallback.setColorFilter(MUTE);poster.addView(fallback,new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));
            image.bringToFront();
            CircularProgressIndicator spinner=new CircularProgressIndicator(LibraryActivity.this);spinner.setIndeterminate(true);spinner.setIndicatorSize(dp(24));spinner.setTrackThickness(dp(2));poster.addView(spinner,new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));
            TextView badge = posterBadge();
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START); bp.setMargins(dp(6),0,0,dp(6)); poster.addView(badge,bp);
            int width = getResources().getConfiguration().screenWidthDp - 24;
            int cardWidth=Math.max(1,Math.round(width/(float)cols-12));
            // Each tag has its own contrast surface, positioned over the top-right of the artwork.
            LinearLayout tags=row();tags.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            TextView yearBadge=posterBadge(),genreBadge=posterBadge();
            genreBadge.setMaxWidth(dp(Math.max(24,cardWidth-119)));
            tags.addView(yearBadge,new LinearLayout.LayoutParams(-2,-2));
            LinearLayout.LayoutParams genreParams=new LinearLayout.LayoutParams(-2,-2);genreParams.setMarginStart(dp(4));tags.addView(genreBadge,genreParams);
            FrameLayout.LayoutParams tagParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
            tagParams.setMargins(dp(48),dp(6),dp(6),0);poster.addView(tags,tagParams);
            ImageView more=new ImageView(LibraryActivity.this);more.setImageResource(R.drawable.flickbase_more);more.setColorFilter(Color.WHITE);
            more.setScaleType(ImageView.ScaleType.CENTER_INSIDE);more.setPadding(dp(8),dp(8),dp(8),dp(8));
            more.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),shape(0xe6000000,7),shape(Color.WHITE,7)));
            more.setContentDescription("Film options");more.setClickable(true);more.setFocusable(true);
            FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(dp(40),dp(40),Gravity.TOP|Gravity.START);mp.setMargins(dp(6),dp(6),0,0);poster.addView(more,mp);
            card.addView(poster,new LinearLayout.LayoutParams(-1,dp(cardWidth*1.48f)));
            TextView title = label("",14,TEXT,true);title.setSingleLine(true);title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(dp(10),0,dp(10),0);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(9); card.addView(title,tp);
            LinearProgressIndicator track=new LinearProgressIndicator(LibraryActivity.this);track.setTrackThickness(dp(3));track.setTrackCornerRadius(dp(2));track.setIndicatorColor(ACCENT);track.setMax(1000);
            LinearLayout.LayoutParams pr=new LinearLayout.LayoutParams(-1,dp(5));pr.topMargin=dp(7);pr.setMargins(dp(10),dp(7),dp(10),0);card.addView(track,pr);
            return new Holder(frame,image,badge,title,yearBadge,genreBadge,track,spinner,fallback,more);
        }
        @Override public void onBindViewHolder(Holder h,int pos) {
            JSONObject f = films.get(pos);
            String filmTitle=f.optString("title");h.title.setText(filmTitle);h.itemView.setContentDescription(filmTitle);
            List<String> tags=FilmMetadata.genreList(f);
            String year=f.optString("year"),genre=tags.isEmpty()?"":tags.get(0);
            h.yearBadge.setText(year);h.yearBadge.setVisibility(year.isEmpty()?View.GONE:View.VISIBLE);
            h.genreBadge.setText(genre);h.genreBadge.setVisibility(genre.isEmpty()?View.GONE:View.VISIBLE);
            String uri=f.optString("uri");h.itemView.setTag(uri);String ed=unavailableFiles.contains(uri)?"File unavailable":f.optString("edition"); h.badge.setText(ed); h.badge.setVisibility(ed.isEmpty()?View.GONE:View.VISIBLE);
            h.spinner.setVisibility(View.VISIBLE);h.fallback.setVisibility(View.GONE);
            FilmArtwork.load(LibraryActivity.this,h.image,f.optString("localArt"),f.optString("poster"),f.optString("uri"),false,()->{h.spinner.setVisibility(View.GONE);h.fallback.setVisibility(h.image.getDrawable()==null?View.VISIBLE:View.GONE);});
            long duration=f.optLong("duration"), position=f.optLong("position");
            h.track.setVisibility(duration>0 && position>0? View.VISIBLE:View.INVISIBLE);
            h.track.setProgressCompat(duration<=0?0:(int)(1000*Math.min(1f,position/(float)duration)),false);
            h.itemView.animate().cancel();h.itemView.setAlpha(1);h.itemView.setScaleX(1);h.itemView.setScaleY(1);h.itemView.setTranslationX(0);h.itemView.setTranslationY(0);
            h.more.setOnClickListener(v->cardActions(v,uri));
            h.itemView.setOnClickListener(v -> {selected=f.optString("uri"); render(true); if(f.optString("imdbId").isEmpty() && f.optString("localArt").isEmpty() && autoAttempted.add(selected)) matchFilm(f,f.optString("title"),true);});
        }
        @Override public int getItemCount(){return films.size();}
        class Holder extends RecyclerView.ViewHolder {
            final ImageView image,fallback,more; final TextView badge,title,yearBadge,genreBadge; final LinearProgressIndicator track;final CircularProgressIndicator spinner;
            Holder(View v,ImageView i,TextView b,TextView t,TextView y,TextView g,LinearProgressIndicator track,CircularProgressIndicator spinner,ImageView fallback,ImageView more){super(v);this.more=more;image=i;badge=b;title=t;yearBadge=y;genreBadge=g;this.track=track;this.spinner=spinner;this.fallback=fallback;}
        }
    }
    private void detail(JSONObject f) {
        LinearLayout top=row();top.setPadding(dp(12),dp(2),dp(12),dp(2));
        MaterialButton back=(MaterialButton)button("Library",false,()->{selected=null;render(true);});
        back.setIconResource(R.drawable.flickbase_library);back.setIconTint(ColorStateList.valueOf(TEXT));back.setIconGravity(MaterialButton.ICON_GRAVITY_START);
        back.setBackgroundTintList(ColorStateList.valueOf(PANEL));top.addView(back,new LinearLayout.LayoutParams(-2,dp(44)));
        View space=new View(this);top.addView(space,new LinearLayout.LayoutParams(0,1,1));
        MaterialButton more=(MaterialButton)button("More",false,()->filmActions(f));more.setIconResource(R.drawable.flickbase_more);more.setIconTint(ColorStateList.valueOf(TEXT));top.addView(more,new LinearLayout.LayoutParams(-2,dp(44)));
        root.addView(top,new LinearLayout.LayoutParams(-1,dp(56)));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        LinearLayout content=vertical();scroll.addView(content,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        int w=getResources().getConfiguration().screenWidthDp;
        FrameLayout banner=new FrameLayout(this);banner.setBackgroundColor(PANEL);
        content.addView(banner,new LinearLayout.LayoutParams(-1,dp(Math.min(210,Math.max(130,w*.28f)))));
        ImageView bg=new ImageView(this);bg.setScaleType(ImageView.ScaleType.CENTER_CROP);banner.addView(bg,new FrameLayout.LayoutParams(-1,-1));
        FilmArtwork.load(this,bg,"",f.optString("backdrop"),f.optString("uri"),true);
        View lowerShade=new View(this);lowerShade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00000000,0x11000000,0xBF111216}));banner.addView(lowerShade,new FrameLayout.LayoutParams(-1,-1));
        if(!f.optString("logo").isEmpty()){
            ImageView logo=new ImageView(this);logo.setScaleType(ImageView.ScaleType.FIT_START);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(Math.min(240,w-48)),dp(56),Gravity.BOTTOM|Gravity.START);
            lp.setMargins(dp(20),0,0,dp(14));banner.addView(logo,lp);FilmArtwork.load(this,logo,"",f.optString("logo"),"",true);
        }
        LinearLayout details=row();details.setGravity(Gravity.TOP);details.setPadding(dp(20),dp(12),dp(20),dp(22));content.addView(details);
        if(w>=500){
            ImageView poster=new ImageView(this);poster.setScaleType(ImageView.ScaleType.CENTER_CROP);poster.setBackground(shape(PANEL,7));poster.setClipToOutline(true);
            int pw=Math.min(166,(int)(w*.23f));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(pw),dp(pw*1.48f));pp.setMarginEnd(dp(20));details.addView(poster,pp);
            FilmArtwork.load(this,poster,f.optString("localArt"),f.optString("poster"),f.optString("uri"),false);
        }
        LinearLayout text=vertical();details.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        TextView title=label(f.optString("title"),w>600?27:24,TEXT,true);title.setMaxLines(3);text.addView(title);
        long duration=f.optLong("duration"),pos=f.optLong("position");
        if(unavailableFiles.contains(f.optString("uri"))){gap(text,6);text.addView(label("Video file unavailable. Reconnect storage or choose the film again.",13,MUTE,false));}
        String meta=f.optString("year");
        if(!f.optString("edition").isEmpty())meta+=(meta.isEmpty()?"":"  ·  ")+f.optString("edition");
        if(duration>0)meta+=(meta.isEmpty()?"":"  ·  ")+duration/60000+" min";
        if(!meta.isEmpty()){gap(text,5);text.addView(label(meta,14,MUTE,false));}
        List<String> tags=FilmMetadata.genreList(f);
        if(!tags.isEmpty()){gap(text,10);ChipGroup group=new ChipGroup(this);for(String genre:tags){Chip chip=new Chip(this);chip.setText(genre);chip.setCheckable(false);chip.setClickable(false);group.addView(chip);}text.addView(group);}
        boolean resume=pos>5000&&(duration<=0||duration-pos>30000);
        LinearLayout actions=row();gap(text,14);
        MaterialButton play=(MaterialButton)button(resume?"Resume":"Play",true,()->play(f,resume?pos:0));play.setIconResource(R.drawable.ic_play_arrow_24dp);play.setIconTint(ColorStateList.valueOf(ON_ACCENT));play.setCornerRadius(dp(26));
        actions.addView(play,new LinearLayout.LayoutParams(0,dp(52),1));
        if(resume){MaterialButton restart=(MaterialButton)button("Restart",false,()->play(f,0));restart.setIconResource(R.drawable.flickbase_history);restart.setIconTint(ColorStateList.valueOf(TEXT));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-2,dp(52));rp.setMarginStart(dp(8));actions.addView(restart,rp);}
        text.addView(actions);
        if(duration>0&&pos>0){LinearProgressIndicator progress=new LinearProgressIndicator(this);progress.setTrackThickness(dp(4));progress.setIndicatorColor(ACCENT);progress.setMax(1000);progress.setProgressCompat((int)(1000*Math.min(1f,pos/(float)duration)),false);gap(text,10);text.addView(progress,new LinearLayout.LayoutParams(-1,dp(6)));}
        gap(text,16);String overview=f.optString("overview");
        if(!overview.isEmpty()){TextView synopsis=label("Synopsis",16,TEXT,true);text.addView(synopsis);gap(text,6);TextView copy=label(overview,14,TEXT,false);copy.setLineSpacing(dp(4),1.12f);text.addView(copy);}
        gap(text,16);MaterialButton subtitle=(MaterialButton)button(f.optString("subtitle").isEmpty()?"Add subtitle file":"Change subtitle file",false,()->pickFor(SUB,"*/*",f.optString("uri")));subtitle.setIconResource(R.drawable.flickbase_subtitles);subtitle.setIconTint(ColorStateList.valueOf(TEXT));text.addView(subtitle,new LinearLayout.LayoutParams(-1,dp(48)));
    }
    private void cardActions(View anchor,String uri){
        JSONObject f=FilmStore.get(this,uri);if(f==null)return;
        androidx.appcompat.widget.PopupMenu menu=new androidx.appcompat.widget.PopupMenu(this,anchor);
        menu.getMenu().add(0,1,0,"Edit film title");
        menu.getMenu().add(0,2,1,"Find film details");
        menu.getMenu().add(0,3,2,"Choose poster");
        menu.getMenu().add(0,4,3,"Choose video file");
        menu.getMenu().add(0,5,4,f.optString("subtitle").isEmpty()?"Add subtitle file":"Change subtitle file");
        menu.getMenu().add(0,6,5,"Remove from library");
        menu.setOnMenuItemClickListener(item->{
            JSONObject current=FilmStore.get(this,uri);if(current==null)return true;
            switch(item.getItemId()){
                case 1:edit(current);break;
                case 2:selected=uri;render(false);searchDialog(current);break;
                case 3:pickFor(ART,"image/*",uri);break;
                case 4:pickFor(REPLACE,"video/*",uri);break;
                case 5:pickFor(SUB,"*/*",uri);break;
                case 6:confirmRemove(current);break;
            }
            return true;
        });
        menu.show();
    }
    private void confirmRemove(JSONObject film){
        String uri=film.optString("uri");
        showDialog(new MaterialAlertDialogBuilder(this).setTitle("Remove film?")
            .setMessage("The video file will stay on your device.")
            .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,i)->{
                JSONObject current=FilmStore.get(this,uri);if(current==null)return;
                scanToken++;if(scanTask!=null)scanTask.cancel(true);
                FilmStore.remove(this,uri);unavailableFiles.remove(uri);
                removedFilms(java.util.Collections.singletonList(current),true);
            }));
    }
    private void pickFor(int request,String type,String uri){pickerUri=uri;pick(request,type);}
    private void filmActions(JSONObject f){
        java.util.List<String> names=new java.util.ArrayList<>();java.util.List<Runnable> actions=new java.util.ArrayList<>();
        names.add("Find film details");actions.add(()->searchDialog(f));
        names.add("Edit title and edition");actions.add(()->edit(f));
        names.add("Choose poster");actions.add(()->pickFor(ART,"image/*",f.optString("uri")));
        names.add("Choose video file");actions.add(()->pickFor(REPLACE,"video/*",f.optString("uri")));
        if(!f.optString("subtitle").isEmpty()){names.add("Remove subtitle file");actions.add(()->{f.remove("subtitle");FilmStore.put(this,f);render(false);});}
        names.add("Remove from library");actions.add(()->confirmRemove(f));
        showDialog(new MaterialAlertDialogBuilder(this).setTitle("Film options").setItems(names.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null));
    }
    private void showDialog(MaterialAlertDialogBuilder builder){FlickMotion.show(builder.create(),this);}
    private void pick(int request,String type) {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(i,request); } catch(Exception e){toast("No document picker available");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        final String target=pickerUri!=null?pickerUri:selected;pickerUri=null;
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(request==FOLDER){
            try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
            catch(SecurityException e){toast("Unable to keep access to this folder.");return;}
            FlickTheme.prefs(this).edit().putString(SCAN_FOLDER,uri.toString()).putBoolean(SCAN_DEFERRED,true).apply();
            if(foreground)scanLibrary(true);return;
        }
        if(request!=ADD&&request!=ART&&request!=SUB&&request!=REPLACE)return;
        try {getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
        catch(SecurityException e){toast("Choose a file from a provider that supports persistent access.");return;}
        if(request==ADD||request==REPLACE){
            String value=uri.toString();android.content.Context app=getApplicationContext();
            List<JSONObject> snapshot=FilmStore.list(this);
            scanExecutor.execute(()->{
                FilmIdentity picked=FilmFiles.describe(app,value,"",-1);
                java.util.Map<String,FilmIdentity> known=new java.util.HashMap<>();
                for(JSONObject f:snapshot){
                    String existing=f.optString("uri");
                    known.put(existing,FilmFiles.describe(app,existing,f.optString("fileName"),f.optLong("fileSize",-1)));
                }
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing())return;
                    // Retire an older scan snapshot before writing a new document grant.
                    scanToken++;if(scanTask!=null)scanTask.cancel(true);
                    JSONObject film=request==REPLACE?FilmStore.replaceFile(this,target,picked,known):FilmStore.importFilm(this,picked,known);
                    if(film==null)return;
                    String updated=film.optString("uri");if(request==ADD||java.util.Objects.equals(selected,target))selected=updated;
                    unavailableFiles.remove(updated);unavailableFiles.remove(target);render(true);
                    if(request==ADD&&film.optString("imdbId").isEmpty()&&autoAttempted.add(selected))matchFilm(film,film.optString("title"),true);
                    if(request==REPLACE)toast("Video file updated.");
                });
            });
        }else if(target!=null){
            JSONObject film=FilmStore.get(this,target);if(film==null)return;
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
        if(checkingPlay)return;
        checkingPlay=true;
        String key=f.optString("uri"),subtitle=f.optString("subtitle");
        android.content.Context app=getApplicationContext();
        scanExecutor.execute(()->{
            FilmFiles.Status status=FilmFiles.probe(app,key);
            boolean subOk=subtitle.isEmpty()||FilmFiles.probe(app,subtitle)==FilmFiles.Status.AVAILABLE;
            runOnUiThread(()->{
                checkingPlay=false;
                if(!foreground||isDestroyed()||isFinishing()||!key.equals(selected))return;
                JSONObject current=FilmStore.get(this,key);if(current==null)return;
                if(status==FilmFiles.Status.MISSING){
                    java.util.Map<String,FilmFiles.Status> statuses=new java.util.HashMap<>();statuses.put(key,status);
                    FilmStore.Changes changes=FilmStore.reconcile(this,"",new FilmFiles.Scan(),statuses,java.util.Collections.emptyMap());
                    removedFilms(changes.removed);return;
                }
                if(status!=FilmFiles.Status.AVAILABLE){
                    unavailableFiles.add(key);render(false);toast("Video file unavailable. Check your storage and try again.");return;
                }
                unavailableFiles.remove(key);
                Intent i=new Intent(this,PlayerActivity.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(key));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                i.putExtra(FilmStore.EXTRA_FILM_TITLE,current.optString("title"));
                i.putExtra(FilmStore.EXTRA_FILM_POSITION,position);
                if(subOk&&!subtitle.isEmpty())i.putExtra(FilmStore.EXTRA_FILM_SUBTITLE,subtitle);
                else if(!subOk)toast("Subtitle file is unavailable. Playing without it.");
                try{startActivity(i);FlickMotion.activity(this);}
                catch(RuntimeException error){toast("Could not open this film.");}
            });
        });
    }
    private void edit(JSONObject f) {
        LinearLayout box=vertical();box.setPadding(dp(24),dp(12),dp(24),0);
        EditText title=addField(box,"Film title",f.optString("title"));gap(box,8);
        EditText edition=addField(box,"Edition (optional)",f.optString("edition"));
        showDialog(new MaterialAlertDialogBuilder(this).setTitle("Edit film").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{
            JSONObject current=FilmStore.get(this,f.optString("uri"));if(current==null)return;
            if(!title.getText().toString().trim().isEmpty())FilmStore.field(current,"title",title.getText().toString().trim());
            FilmStore.field(current,"edition",edition.getText().toString().trim());FilmStore.put(this,current);render(false);
        }));
    }
    private void openSettings(String page) {
        startActivity(new Intent(this,SettingsActivity.class).putExtra("page",page));
        FlickMotion.activity(this);
    }
    private EditText addField(LinearLayout body,String hint,String text){
        TextInputLayout container=new TextInputLayout(this);
        container.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);container.setHint(hint);
        TextInputEditText input=new TextInputEditText(container.getContext());input.setSingleLine();input.setText(text);
        container.addView(input,new LinearLayout.LayoutParams(-1,-2));body.addView(container,new LinearLayout.LayoutParams(-1,-2));return input;
    }
    private void searchDialog(JSONObject film) {
        LinearLayout box=vertical();box.setPadding(dp(24),dp(8),dp(24),dp(8));
        EditText name=addField(box,"Film title",film.optString("title"));name.selectAll();
        showDialog(new MaterialAlertDialogBuilder(this).setTitle("Find film").setView(box).setNegativeButton("Cancel",null)
            .setPositiveButton("Search",(d,i)->matchFilm(film,name.getText().toString().trim(),false)));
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
        FlickMotion.show(dialog,this);
    }
    private void applyMatch(JSONObject original,JSONObject result) {
        int token=++op;showLoading("Loading film details");FilmArtwork.IO.execute(()->{
            JSONObject resolved=result;
            try{resolved=FilmMetadata.details(result.optString("id"));}catch(Exception ignored){}
            final JSONObject data=resolved;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=op)return;
                hideLoading();JSONObject f=FilmStore.get(this,original.optString("uri"));if(f==null)return;
                applyFilmMetadata(f,result,data);FilmStore.put(this,f);
                render(true);
            });
        });
    }
    private void applyFilmMetadata(JSONObject f,JSONObject result,JSONObject data){
        FilmStore.field(f,"imdbId",result.optString("id"));String title=FilmMetadata.name(data);
        FilmStore.field(f,"title",title.isEmpty()?FilmMetadata.name(result):title);
        FilmStore.field(f,"overview",data.optString("description",result.optString("description")));
        FilmStore.field(f,"year",FilmMetadata.year(data));FilmStore.field(f,"genres",FilmMetadata.genres(data));
        String poster=FilmMetadata.image(data,"poster");if(poster.isEmpty())poster=FilmMetadata.image(result,"poster");
        FilmStore.field(f,"poster",poster);FilmStore.field(f,"backdrop",FilmMetadata.image(data,"background"));
        FilmStore.field(f,"logo",FilmMetadata.image(data,"logo"));
    }
    private void showLoading(String message){
        hideLoading();LinearLayout content=row();content.setPadding(dp(22),dp(22),dp(22),dp(22));
        CircularProgressIndicator progress=new CircularProgressIndicator(this);progress.setIndeterminate(true);
        content.addView(progress,new LinearLayout.LayoutParams(dp(36),dp(36)));
        TextView label=label(message,15,TEXT,false);label.setPadding(dp(16),0,0,0);content.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        loading=new MaterialAlertDialogBuilder(this).setView(content).setNegativeButton("Cancel",(d,i)->op++).create();
        loading.setOnCancelListener(d->op++);FlickMotion.show(loading,this);
    }
    private void hideLoading(){if(loading!=null){loading.dismiss();loading=null;}}
    @Override protected void onDestroy(){scanToken++;if(scanTask!=null)scanTask.cancel(true);scanExecutor.shutdownNow();hideLoading();super.onDestroy();}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
}
