package com.brouken.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** The library stores document URIs, never copies the video files. */
final class FilmStore {
    static final String EXTRA_FILM_TITLE = "openflickbase.title";
    static final String EXTRA_FILM_SUBTITLE = "openflickbase.subtitle";
    static final String EXTRA_FILM_POSITION = "openflickbase.position";
    private static final String PREFS = "flickbase_library";
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
    static synchronized List<JSONObject> list(Context c) {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("films", "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getJSONObject(i));
        } catch (Exception ignored) {}
        return out;
    }
    static synchronized JSONObject get(Context c, String uri) {
        for (JSONObject film : list(c)) if (uri.equals(film.optString("uri"))) return film;
        return null;
    }
    static synchronized void put(Context c, JSONObject film) {
        List<JSONObject> films = list(c);
        String uri = film.optString("uri");
        boolean replaced = false;
        for (int i = 0; i < films.size(); i++) {
            if (uri.equals(films.get(i).optString("uri"))) {
                films.set(i, film);
                replaced = true;
                break;
            }
        }
        if (!replaced) films.add(0, film);
        prefs(c).edit().putString("films", new JSONArray(films).toString()).apply();
    }
    private static FilmIdentity saved(JSONObject f) {
        return new FilmIdentity(f.optString("uri"),f.optString("filePath"),f.optString("mediaIdentity"),
            f.optString("fileName"),f.optLong("fileSize",-1));
    }
    private static FilmIdentity identity(JSONObject f,FilmIdentity fresh) {
        FilmIdentity old=saved(f);if(fresh==null)return old;
        return new FilmIdentity(fresh.uri,fresh.path.isEmpty()?old.path:fresh.path,
            fresh.media.isEmpty()?old.media:fresh.media,fresh.name.isEmpty()?old.name:fresh.name,
            fresh.size>0?fresh.size:old.size);
    }
    private static void remember(JSONObject f,FilmIdentity info){
        field(f,"fileName",info.name);field(f,"filePath",info.path);
        field(f,"mediaIdentity",info.media);field(f,"fileSize",info.size);
    }
    private static boolean same(FilmIdentity a,FilmIdentity b){
        return FilmFiles.key(a.uri).equals(FilmFiles.key(b.uri))||a.sameFile(b);
    }
    private static java.util.Set<String> keys(FilmIdentity info){
        java.util.Set<String> keys=new java.util.HashSet<>();
        keys.add(FilmFiles.key(info.uri));keys.add(FilmFiles.documentKey(info.uri));
        if(!info.path.isEmpty())keys.add("path:"+info.path);
        if(!info.media.isEmpty())keys.add("media:"+info.media);
        return keys;
    }
    static synchronized void remove(Context c,String uri){
        java.util.Set<String> excluded=new java.util.HashSet<>(prefs(c).getStringSet("excluded",java.util.Collections.emptySet()));
        List<JSONObject> films=list(c);
        for(JSONObject f:films)if(uri.equals(f.optString("uri")))excluded.addAll(keys(saved(f)));
        films.removeIf(f->uri.equals(f.optString("uri")));
        prefs(c).edit().putStringSet("excluded",excluded).putString("films",new JSONArray(films).toString()).apply();
    }
    /** Preserve artwork, subtitles and the most recent playback position when merging two URI aliases. */
    private static void merge(JSONObject target,JSONObject other){
        boolean preferMetadata=target.optString("imdbId").isEmpty()&&!other.optString("imdbId").isEmpty();
        java.util.Iterator<String> it=other.keys();
        while(it.hasNext()){
            String k=it.next();
            if(k.equals("uri")||k.equals("scanFolder")||k.startsWith("file")||k.equals("mediaIdentity")
                ||k.equals("position")||k.equals("duration")||k.equals("watchedAt"))continue;
            Object v=other.opt(k);if(v==null||v==JSONObject.NULL||v.toString().isEmpty())continue;
            if(!target.has(k)||target.optString(k).isEmpty()||preferMetadata&&(k.equals("title")||k.equals("imdbId")
                ||k.equals("poster")||k.equals("backdrop")||k.equals("logo")||k.equals("overview")||k.equals("year")||k.equals("genres")))
                field(target,k,v);
        }
        if(other.optLong("watchedAt")>target.optLong("watchedAt")||
            other.optLong("watchedAt")==target.optLong("watchedAt")&&other.optLong("position")>target.optLong("position")){
            for(String k:new String[]{"position","duration","watchedAt"})if(other.has(k))field(target,k,other.opt(k));
        }else if(target.optLong("duration")<=0&&other.optLong("duration")>0)field(target,"duration",other.optLong("duration"));
    }
    static synchronized JSONObject importFilm(Context c,FilmIdentity picked,java.util.Map<String,FilmIdentity> identities){
        List<JSONObject> films=list(c);
        JSONObject chosen=null;List<JSONObject> aliases=new ArrayList<>();
        for(JSONObject f:films) {
            FilmIdentity i=identity(f,identities.get(f.optString("uri")));
            if(same(picked,i))aliases.add(f);
        }
        if(aliases.isEmpty()){
            JSONObject candidate=null;
            for(JSONObject f:films)if(picked.sameNameAndSize(identity(f,identities.get(f.optString("uri"))))){
                if(candidate!=null){candidate=null;break;}candidate=f;
            }
            if(candidate!=null)aliases.add(candidate);
        }
        if(!aliases.isEmpty()){
            chosen=aliases.get(0);
            for(int i=1;i<aliases.size();i++){merge(chosen,aliases.get(i));films.remove(aliases.get(i));}
            // Use the newly granted document, rather than the old potentially stale one.
            field(chosen,"uri",picked.uri);
        }else{
            String name=picked.name.isEmpty()?"Untitled":picked.name;
            chosen=newFilm(Uri.parse(picked.uri),titleFromFile(name),editionFromFile(name));
            field(chosen,"yearHint",FilmName.year(name));films.add(0,chosen);
        }
        remember(chosen,picked);
        java.util.Set<String> excluded=new java.util.HashSet<>(prefs(c).getStringSet("excluded",java.util.Collections.emptySet()));
        excluded.removeAll(keys(picked));
        prefs(c).edit().putStringSet("excluded",excluded).putString("films",new JSONArray(films).toString()).apply();
        return chosen;
    }
    static synchronized JSONObject replaceFile(Context c,String original,FilmIdentity picked,java.util.Map<String,FilmIdentity> known){
        List<JSONObject> films=list(c);
        JSONObject chosen=null;
        for(JSONObject film:films)if(original.equals(film.optString("uri"))){chosen=film;break;}
        if(chosen==null)return null;
        java.util.Set<String> excluded=new java.util.HashSet<>(prefs(c).getStringSet("excluded",java.util.Collections.emptySet()));
        excluded.addAll(keys(saved(chosen)));
        for(JSONObject film:new ArrayList<>(films)){
            if(film==chosen)continue;
            FilmIdentity info=identity(film,known.get(film.optString("uri")));
            if(same(picked,info)){merge(chosen,film);films.remove(film);}
        }
        field(chosen,"uri",picked.uri);chosen.remove("scanFolder");remember(chosen,picked);
        excluded.removeAll(keys(picked));
        prefs(c).edit().putStringSet("excluded",excluded).putString("films",new JSONArray(films).toString()).apply();
        return chosen;
    }
    static final class Changes {
        final List<JSONObject> added=new ArrayList<>(),removed=new ArrayList<>();
        final java.util.Set<String> unavailable=new java.util.HashSet<>();
        final java.util.Map<String,String> relinked=new java.util.HashMap<>();
        int duplicates;
    }
    private static FilmFiles.Entry match(FilmIdentity movie,List<FilmFiles.Entry> entries){
        for(FilmFiles.Entry e:entries)if(same(movie,e.identity))return e;
        FilmFiles.Entry unique=null;
        for(FilmFiles.Entry e:entries)if(movie.sameNameAndSize(e.identity)){
            if(unique!=null)return null;unique=e;
        }
        return unique;
    }
    static synchronized Changes reconcile(Context c,String folder,FilmFiles.Scan scan,java.util.Map<String,FilmFiles.Status> statuses,
                                          java.util.Map<String,FilmIdentity> identities) {
        Changes changes=new Changes();
        List<JSONObject> films=list(c),kept=new ArrayList<>();
        List<FilmFiles.Entry> discovered=new ArrayList<>();
        for(FilmFiles.Entry e:scan.entries){
            if(e.status==FilmFiles.Status.MISSING||statuses.get(e.uri)==FilmFiles.Status.MISSING)continue;
            int existing=-1;
            for(int i=0;i<discovered.size();i++)if(same(e.identity,discovered.get(i).identity)){existing=i;break;}
            if(existing<0)discovered.add(e);
            else if(e.status==FilmFiles.Status.AVAILABLE&&discovered.get(existing).status!=FilmFiles.Status.AVAILABLE)discovered.set(existing,e);
        }
        java.util.Set<String> present=new java.util.HashSet<>();
        java.util.Set<String> excluded=prefs(c).getStringSet("excluded",java.util.Collections.emptySet());
        for(JSONObject f:films){
            String uri=f.optString("uri");FilmIdentity info=identity(f,identities.get(uri));
            FilmFiles.Status status=statuses.get(uri);
            FilmFiles.Entry entry=match(info,discovered);
            if(entry!=null&&entry.status!=FilmFiles.Status.AVAILABLE&&status==FilmFiles.Status.MISSING)entry=null;
            String root=FilmFiles.folderPath(folder);
            boolean inside=folder.equals(f.optString("scanFolder"))||(!root.isEmpty()&&info.path.startsWith(root+"/"));
            boolean absent=scan.complete&&!folder.isEmpty()&&inside&&entry==null
                &&status!=null&&status!=FilmFiles.Status.AVAILABLE;
            if(entry==null&&(status==FilmFiles.Status.MISSING||absent)){
                JSONObject live=null;
                for(JSONObject other:films){
                    String candidate=other.optString("uri");
                    if(!uri.equals(candidate)&&statuses.get(candidate)==FilmFiles.Status.AVAILABLE&&same(info,identity(other,identities.get(candidate)))){
                        live=other;break;
                    }
                }
                if(live==null){changes.removed.add(f);continue;}
                String target=live.optString("uri");changes.relinked.put(uri,target);field(f,"uri",target);
                info=identity(live,identities.get(target));uri=target;status=FilmFiles.Status.AVAILABLE;
            }
            if(entry!=null){
                field(f,"scanFolder",folder);
                if(!uri.equals(entry.uri)&&entry.status==FilmFiles.Status.AVAILABLE){changes.relinked.put(uri,entry.uri);field(f,"uri",entry.uri);uri=entry.uri;status=entry.status;}
                if(uri.equals(entry.uri))info=entry.identity;present.add(entry.uri);
            }
            remember(f,info);
            JSONObject duplicate=null;
            for(JSONObject prev:kept)if(same(saved(prev),saved(f))){duplicate=prev;break;}
            if(duplicate!=null){
                merge(duplicate,f);changes.relinked.put(f.optString("uri"),duplicate.optString("uri"));changes.duplicates++;
                continue;
            }
            kept.add(f);
            if(status==FilmFiles.Status.UNAVAILABLE||status==FilmFiles.Status.MISSING)changes.unavailable.add(uri);
        }
        for(FilmFiles.Entry entry:discovered){
            if(entry.status!=FilmFiles.Status.AVAILABLE||present.contains(entry.uri)||!java.util.Collections.disjoint(excluded,keys(entry.identity)))continue;
            JSONObject movie=newFilm(Uri.parse(entry.uri),titleFromFile(entry.name),editionFromFile(entry.name));
            field(movie,"yearHint",FilmName.year(entry.name));field(movie,"scanFolder",folder);remember(movie,entry.identity);
            kept.add(0,movie);changes.added.add(movie);
        }
        prefs(c).edit().putString("films",new JSONArray(kept).toString()).apply();
        return changes;
    }
    static synchronized void progress(Context c, Uri uri, long position, long duration) {
        if (uri == null || position < 0 || duration <= 0) return;
        JSONObject film = get(c, uri.toString());
        if (film == null) return;
        field(film, "position", Math.min(position, duration));
        field(film, "duration", duration);
        field(film, "watchedAt", System.currentTimeMillis());
        put(c, film);
    }
    static void field(JSONObject film, String key, Object value) {
        try { film.put(key, value); } catch (Exception e) { throw new IllegalArgumentException(key, e); }
    }
    static JSONObject newFilm(Uri uri, String title, String edition) {
        JSONObject film = new JSONObject();
        field(film, "uri", uri.toString());
        field(film, "title", title);
        field(film, "edition", edition);
        return film;
    }
    static String titleFromFile(String file) { return FilmName.clean(file); }
    static String editionFromFile(String file) { return FilmName.edition(file); }
}
