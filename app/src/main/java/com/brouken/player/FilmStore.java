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
        List<JSONObject> films = list(c);
        films.removeIf(f -> uri.equals(f.optString("uri")));
        prefs(c).edit().putString("films", new JSONArray(films).toString()).apply();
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
    static String titleFromFile(String file) {
        String s = file.replaceFirst("(?i)\\.(mp4|mkv|webm|avi|mov|m4v|ts)$", "");
        s = s.replaceAll("[._]+", " ").replaceAll("(?i)\\s+(?:19|20)\\d{2}(?=\\s|$).*$", "")
                .replaceAll("(?i)\\s+(?:extended(?: cut| version)?|director'?s cut|2160p|1080p|720p|WEB[- ]?DL|WEBRip|BluRay|x26[45])(?=\\s|$).*$", "")
                .trim();
        return s.isEmpty() ? file : s;
    }
    static String editionFromFile(String file) {
        String s = file.toLowerCase(java.util.Locale.ROOT).replaceAll("[._-]+", " ");
        if (s.contains("extended")) return "Extended cut";
        if (s.contains("director") && s.contains("cut")) return "Director's cut";
        return "";
    }
    static String key(Context c) { return prefs(c).getString("tmdb_key", ""); }
    static void key(Context c, String key) { prefs(c).edit().putString("tmdb_key", key.trim()).apply(); }
}
