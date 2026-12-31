package com.brouken.player;

import android.app.AlertDialog;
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
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONObject;
import java.util.List;

public final class LibraryActivity extends AppCompatActivity {
    private static final int BG = 0xff101114, PANEL = 0xff202227, TEXT = 0xfff3f2f1, MUTE = 0xffa4a6ad, ACCENT = 0xffc2d5ee;
    private static final int ADD = 901, ART = 902, SUB = 903;
    private String selected;
    private LinearLayout root;
    private int op = 0;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if (saved != null) selected = saved.getString("selected");
    }
    @Override protected void onResume() { super.onResume(); render(false); }
    @Override protected void onSaveInstanceState(Bundle out) { out.putString("selected", selected); super.onSaveInstanceState(out); }
    @Override public void onBackPressed() {
        if (selected != null) { selected = null; render(true); } else super.onBackPressed();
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
        TextView t = label(text, 15, primary ? BG : TEXT, true);
        t.setGravity(Gravity.CENTER); t.setMinHeight(dp(48)); t.setPadding(dp(16), dp(8), dp(16), dp(8));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28888888), shape(primary ? TEXT : PANEL, 12), null));
        t.setFocusable(true); t.setOnClickListener(v -> action.run()); return t;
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
        setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
        if (selected == null) library(); else detail(film);
        if (animate) {
            root.setAlpha(0f); root.setTranslationY(dp(7));
            root.animate().alpha(1).translationY(0).setDuration(230).start();
        }
    }
    private void library() {
        LinearLayout head = row(); head.setPadding(dp(24), dp(16), dp(20), dp(10));
        LinearLayout brand = vertical();
        TextView word = label("OpenFlickbase", 23,TEXT,true); brand.addView(word);
        TextView subtitle = label("YOUR CINEMA", 10,MUTE,true); subtitle.setLetterSpacing(.18f); brand.addView(subtitle);
        head.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        addRowButton(head, button("Settings",false,this::settings));
        head.addView(button("+ Add film",true,() -> pick(ADD,"video/*")));
        root.addView(head);
        List<JSONObject> films = FilmStore.list(this);
        TextView heading = label("Library",32,TEXT,true); heading.setPadding(dp(24),dp(12),dp(24),dp(2)); root.addView(heading);
        TextView count = label(films.size() + (films.size()==1 ? " film" : " films"),14,MUTE,false);
        count.setPadding(dp(24),0,dp(24),dp(14)); root.addView(count);
        if (films.isEmpty()) {
            LinearLayout empty = vertical(); empty.setGravity(Gravity.CENTER); empty.setPadding(dp(28),dp(24),dp(28),dp(24));
            TextView icon = label("▸",56,ACCENT,true); icon.setGravity(Gravity.CENTER); empty.addView(icon);
            TextView title = label("Your films belong here.",22,TEXT,true); title.setGravity(Gravity.CENTER); empty.addView(title); gap(empty,10);
            TextView copy = label("Add a video from your device. Your files stay where they are.",15,MUTE,false); copy.setGravity(Gravity.CENTER); empty.addView(copy); gap(empty,24);
            empty.addView(button("+ Add your first film",true,() -> pick(ADD,"video/*")));
            root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
            return;
        }
        RecyclerView grid = new RecyclerView(this);
        int width = getResources().getConfiguration().screenWidthDp;
        int columns = Math.max(2, Math.min(7, (width-32)/154));
        grid.setLayoutManager(new GridLayoutManager(this,columns)); grid.setClipToPadding(false);
        grid.setPadding(dp(16),dp(5),dp(16),dp(24));
        grid.setAdapter(new Cards(films, columns));
        root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
    }
    private class Cards extends RecyclerView.Adapter<Cards.Holder> {
        final List<JSONObject> films; final int cols;
        Cards(List<JSONObject> f,int c){films=f;cols=c;}
        @Override public Holder onCreateViewHolder(ViewGroup parent,int type) {
            LinearLayout card = vertical(); card.setPadding(dp(7),dp(7),dp(7),dp(12));
            card.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
            FrameLayout poster = new FrameLayout(LibraryActivity.this); poster.setBackground(shape(PANEL,12)); poster.setClipToOutline(true);
            ImageView image = new ImageView(LibraryActivity.this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.addView(image,new FrameLayout.LayoutParams(-1,-1));
            TextView fallback = label("▶",26,ACCENT,true); fallback.setGravity(Gravity.CENTER);
            poster.addView(fallback,new FrameLayout.LayoutParams(-1,-1));
            // Place the placeholder behind the art.
            fallback.bringToFront(); image.bringToFront();
            TextView badge = label("",11,TEXT,true); badge.setPadding(dp(7),dp(4),dp(7),dp(4)); badge.setBackground(shape(0xc8101114,5));
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START); bp.setMargins(dp(6),0,0,dp(6)); poster.addView(badge,bp);
            int width = getResources().getConfiguration().screenWidthDp - 32;
            card.addView(poster,new LinearLayout.LayoutParams(-1,dp((width/(float)cols-14)*1.50f)));
            TextView title = label("",14,TEXT,true); title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(9); card.addView(title,tp);
            TextView sub = label("",12,MUTE,false); card.addView(sub);
            FrameLayout track = new FrameLayout(LibraryActivity.this); track.setBackground(shape(0xff33353b,2));
            View bar = new View(LibraryActivity.this); bar.setBackground(shape(ACCENT,2)); track.addView(bar,new FrameLayout.LayoutParams(0,-1));
            LinearLayout.LayoutParams pr = new LinearLayout.LayoutParams(-1,dp(3)); pr.topMargin=dp(8); card.addView(track,pr);
            return new Holder(card,image,badge,title,sub,track,bar);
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
            h.itemView.setOnClickListener(v -> {selected=f.optString("uri"); render(true);});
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
        content.addView(hero,new LinearLayout.LayoutParams(-1,dp(Math.min(430,Math.max(220,w*.53f)))));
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
            words.addView(im,new LinearLayout.LayoutParams(dp(Math.min(w-48,320)),dp(62)));
            FilmArtwork.load(this,im,"",logo,"",true);
        }
        TextView title=label(f.optString("title"),w>600?36:29,TEXT,true); words.addView(title);
        String meta=f.optString("year"); if(!f.optString("edition").isEmpty())meta+=(meta.isEmpty()?"":"  •  ")+f.optString("edition");
        long duration=f.optLong("duration"); if(duration>0)meta+=(meta.isEmpty()?"":"  •  ")+duration/60000+" min";
        if(!meta.isEmpty()) words.addView(label(meta,14,0xffdddddd,false));
        LinearLayout body=vertical();body.setPadding(dp(24),dp(8),dp(24),dp(25));content.addView(body);
        long pos=f.optLong("position");
        boolean resume=pos>5000 && (duration<=0 || duration-pos>30000);
        LinearLayout playrow=row();
        TextView play=button(resume?"▶  Resume":"▶  Play",true,() -> play(f,resume?pos:0));
        playrow.addView(play,new LinearLayout.LayoutParams(0,dp(52),1));
        if(resume){LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-2,dp(52));rp.setMarginStart(dp(10));playrow.addView(button("Start over",false,() -> play(f,0)),rp);}
        body.addView(playrow);gap(body,18);
        String overview=f.optString("overview");
        if(!overview.isEmpty()){TextView t=label(overview,16,TEXT,false);t.setLineSpacing(dp(4),1);body.addView(t);gap(body,20);}
        body.addView(label("Film information",18,TEXT,true));gap(body,10);
        body.addView(button("Find film artwork & details",false,() -> searchDialog(f)));
        gap(body,8);body.addView(button("Edit title and edition",false,() -> edit(f)));
        gap(body,8);body.addView(button("Choose a poster",false,() -> pick(ART,"image/*")));
        gap(body,8);body.addView(button(f.optString("subtitle").isEmpty()?"Add subtitle file":"Change subtitle file",false,() -> pick(SUB,"*/*")));
        if(!f.optString("subtitle").isEmpty()){gap(body,8);body.addView(button("Remove external subtitle",false,() -> {f.remove("subtitle");FilmStore.put(this,f);render(false);}));}
        gap(body,8);body.addView(button("Remove from library",false,() -> new AlertDialog.Builder(this).setTitle("Remove film?").setMessage("The video file will not be deleted.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,i)->{FilmStore.remove(this,f.optString("uri"));selected=null;render(true);}).show()));
        gap(body,16);body.addView(label("Film artwork and metadata: TMDB, where available.",12,MUTE,false));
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
            if(film==null){String file=fileName(uri);film=FilmStore.newFilm(uri,FilmStore.titleFromFile(file),FilmStore.editionFromFile(file));FilmStore.put(this,film);}
            selected=uri.toString();render(true);
            if(!FilmStore.key(this).isEmpty()&&film.optInt("tmdbId")==0)searchDialog(film);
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
        overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);
    }
    private void edit(JSONObject f) {
        LinearLayout box=vertical();box.setPadding(dp(24),dp(12),dp(24),0);
        EditText title=new EditText(this);title.setSingleLine();title.setHint("Film title");title.setText(f.optString("title"));box.addView(title);
        EditText edition=new EditText(this);edition.setSingleLine();edition.setHint("Edition (optional)");edition.setText(f.optString("edition"));box.addView(edition);
        new AlertDialog.Builder(this).setTitle("Edit film").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{
            if(!title.getText().toString().trim().isEmpty())FilmStore.field(f,"title",title.getText().toString().trim());
            FilmStore.field(f,"edition",edition.getText().toString().trim());FilmStore.put(this,f);render(false);
        }).show();
    }
    private void settings() {
        new AlertDialog.Builder(this).setTitle("OpenFlickbase").setItems(new String[]{"TMDB artwork access","Playback settings","About"},(d,i)->{
            if(i==0)keyDialog(null);
            else if(i==1)startActivity(new Intent(this,SettingsActivity.class));
            else new AlertDialog.Builder(this).setTitle("OpenFlickbase 0.1.0").setMessage("Based on Just (Video) Player by moneytoo and contributors. Playback by AndroidX Media3.\n\nThis product uses the TMDB API but is not endorsed or certified by TMDB.\n\nVideo files remain on your device. Only a film title is sent when you request metadata.").setPositiveButton("OK",null).show();
        }).show();
    }
    private void keyDialog(Runnable after) {
        EditText key=new EditText(this);key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);key.setSingleLine(true);key.setText(FilmStore.key(this));
        LinearLayout box=vertical();box.setPadding(dp(22),dp(8),dp(22),0);box.addView(label("Enter your own TMDB API key or read-access token (themoviedb.org/settings/api). It stays on this device.",14,MUTE,false));box.addView(key);
        new AlertDialog.Builder(this).setTitle("Artwork provider").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{FilmStore.key(this,key.getText().toString());if(after!=null&&!FilmStore.key(this).isEmpty())after.run();}).show();
    }
    private void searchDialog(JSONObject film) {
        if(FilmStore.key(this).isEmpty()){keyDialog(()->searchDialog(film));return;}
        EditText name=new EditText(this);name.setSingleLine();name.setText(film.optString("title"));name.selectAll();
        LinearLayout box=vertical();box.setPadding(dp(24),0,dp(24),0);box.addView(name);
        new AlertDialog.Builder(this).setTitle("Find on TMDB").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Search",(d,i)->search(film,name.getText().toString().trim())).show();
    }
    private void search(JSONObject film,String title) {
        if(title.isEmpty())return; int token=++op;String key=FilmStore.key(this);toast("Looking up film…");
        FilmArtwork.IO.execute(()->{try{
            List<JSONObject> results=FilmMetadata.search(title,key);
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||op!=token||!film.optString("uri").equals(selected))return;
                if(results.isEmpty()){toast("No matches. Try a different title.");return;}
                String[] names=new String[results.size()];
                for(int j=0;j<names.length;j++){JSONObject f=results.get(j);String date=f.optString("release_date");names[j]=f.optString("title")+(date.length()>=4?" ("+date.substring(0,4)+")":"");}
                new AlertDialog.Builder(this).setTitle("Choose a film").setItems(names,(d,i)->applyMatch(film,results.get(i),key)).setNegativeButton("Cancel",null).show();
            });
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&op==token)toast("TMDB unavailable. Check the key and network.");});}});
    }
    private void applyMatch(JSONObject original,JSONObject result,String key) {
        int token=++op; FilmArtwork.IO.execute(()->{
            JSONObject resolved=result;
            try{resolved=FilmMetadata.details(result.optInt("id"),key);}catch(Exception ignored){}
            final JSONObject data=resolved;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=op)return;
                JSONObject f=FilmStore.get(this,original.optString("uri"));if(f==null)return;
                FilmStore.field(f,"tmdbId",result.optInt("id"));FilmStore.field(f,"title",data.optString("title",result.optString("title")));
                FilmStore.field(f,"overview",data.optString("overview",result.optString("overview")));
                String date=data.optString("release_date");FilmStore.field(f,"year",date.length()>=4?date.substring(0,4):"");
                FilmStore.field(f,"poster",FilmMetadata.image(data,"poster_path"));FilmStore.field(f,"backdrop",FilmMetadata.image(data,"backdrop_path"));
                FilmStore.field(f,"logo",FilmMetadata.logo(data));FilmStore.put(this,f); render(true);
            });
        });
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
}
