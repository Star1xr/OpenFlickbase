package com.brouken.player;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

final class FilmMetadata {
    private static final String BASE = "https://api.themoviedb.org/3/";
    static final String IMAGE_BASE = "https://image.tmdb.org/t/p/";
    static List<JSONObject> search(String title, String key) throws Exception {
        JSONObject response = get("search/movie?query=" + URLEncoder.encode(title, "UTF-8")
                + "&include_adult=false&language=en-US", key);
        List<JSONObject> results = new ArrayList<>();
        JSONArray array = response.optJSONArray("results");
        if (array != null) {
            for (int i=0; i < Math.min(array.length(), 12); i++) results.add(array.getJSONObject(i));
        }
        return results;
    }
    static JSONObject details(int id, String key) throws Exception {
        return get("movie/" + id + "?language=en-US&append_to_response=images&include_image_language=en,null", key);
    }
    static String image(JSONObject data, String field) {
        String s = data.optString(field, "");
        return s.equals("null") || !s.startsWith("/") ? "" : s;
    }
    static String logo(JSONObject data) {
        JSONObject images = data.optJSONObject("images");
        JSONArray logos = images == null ? null : images.optJSONArray("logos");
        if (logos == null || logos.length() == 0) return "";
        JSONObject logo = logos.optJSONObject(0);
        return logo == null ? "" : image(logo, "file_path");
    }
    private static JSONObject get(String path, String key) throws Exception {
        boolean v3 = key.matches("[0-9a-fA-F]{32}");
        URL url = new URL(BASE + path + (v3 ? "&api_key=" + URLEncoder.encode(key, "UTF-8") : ""));
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("Accept", "application/json");
        if (!v3) conn.setRequestProperty("Authorization", "Bearer " + key);
        try {
            int code = conn.getResponseCode();
            if (code != 200) throw new java.io.IOException("TMDB returned HTTP " + code);
            try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (out.size() + n > 2_000_000) throw new java.io.IOException("Response too large");
                    out.write(buf, 0, n);
                }
                return new JSONObject(out.toString("UTF-8"));
            }
        } finally { conn.disconnect(); }
    }
}
