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
    static synchronized void remove(Context c, String uri) {
        // Explicitly removed library items stay excluded from folder scans until manually added again.
        java.util.Set<String> excluded=new java.util.HashSet<>(prefs(c).getStringSet("excluded",java.util.Collections.emptySet()));
        excluded.add(FilmFiles.key(uri));prefs(c).edit().putStringSet("excluded",excluded).apply();
        List<JSONObject> films = list(c);
        films.removeIf(f -> uri.equals(f.optString("uri")));
        prefs(c).edit().putString("films", new JSONArray(films).toString()).apply();
    }
    static synchronized void include(Context c,String uri) {
        java.util.Set<String> excluded=new java.util.HashSet<>(prefs(c).getStringSet("excluded",java.util.Collections.emptySet()));
        if(excluded.remove(FilmFiles.key(uri)))prefs(c).edit().putStringSet("excluded",excluded).apply();
    }
    static synchronized JSONObject findDocument(Context c,String uri) {
        String key=FilmFiles.key(uri);
        for(JSONObject film:list(c)) if(key.equals(FilmFiles.key(film.optString("uri"))))return film;
        return null;
    }
    static synchronized JSONObject replaceUri(Context c,String old,String uri) {
        List<JSONObject> films=list(c);
        for(JSONObject f:films)if(old.equals(f.optString("uri"))){
            field(f,"uri",uri);prefs(c).edit().putString("films",new JSONArray(films).toString()).apply();return f;
        }
        return null;
    }
    static final class Changes {
        final List<JSONObject> added=new ArrayList<>(), removed=new ArrayList<>();
        final java.util.Set<String> unavailable=new java.util.HashSet<>();
        final java.util.Map<String,String> relinked=new java.util.HashMap<>();
    }
    static synchronized Changes reconcile(Context c,String folder,FilmFiles.Scan scan,java.util.Map<String,FilmFiles.Status> statuses) {
        Changes changes=new Changes();
        List<JSONObject> films=list(c);
        java.util.Map<String,FilmFiles.Entry> discovered=new java.util.LinkedHashMap<>();
        for(FilmFiles.Entry e:scan.entries)discovered.putIfAbsent(FilmFiles.key(e.uri),e);
        java.util.Set<String> present=new java.util.HashSet<>();
        java.util.Set<String> excluded=prefs(c).getStringSet("excluded",java.util.Collections.emptySet());
        for(java.util.Iterator<JSONObject> it=films.iterator();it.hasNext();) {
            JSONObject f=it.next();
            String uri=f.optString("uri"),key=FilmFiles.key(uri);
            FilmFiles.Status status=statuses.get(uri);
            FilmFiles.Entry entry=discovered.get(key);
            // A complete rescan can prove that a previously scanned document is gone.
            boolean absent=scan.complete&&!folder.isEmpty()&&folder.equals(f.optString("scanFolder"))&&entry==null
                && status!=null&&status!=FilmFiles.Status.AVAILABLE;
            if(entry==null&&(status==FilmFiles.Status.MISSING||absent)) {
                it.remove();changes.removed.add(f);continue;
            }
            if(entry!=null) {
                field(f,"scanFolder",folder);
                if(status!=null&&status!=FilmFiles.Status.AVAILABLE&&!uri.equals(entry.uri)) {
                    changes.relinked.put(uri,entry.uri);field(f,"uri",entry.uri);uri=entry.uri;status=null;
                }
            }
            present.add(key);
            if(status==FilmFiles.Status.UNAVAILABLE||status==FilmFiles.Status.MISSING)changes.unavailable.add(uri);
        }
        for(java.util.Map.Entry<String,FilmFiles.Entry> e:discovered.entrySet()) {
            if(present.contains(e.getKey())||excluded.contains(e.getKey()))continue;
            FilmFiles.Entry item=e.getValue();
            JSONObject movie=newFilm(Uri.parse(item.uri),titleFromFile(item.name),editionFromFile(item.name));
            field(movie,"yearHint",FilmName.year(item.name));field(movie,"scanFolder",folder);
            films.add(0,movie);changes.added.add(movie);
        }
        prefs(c).edit().putString("films",new JSONArray(films).toString()).apply();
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
