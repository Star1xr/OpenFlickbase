package com.brouken.player;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class FilmArtwork {
    static final ExecutorService IO = Executors.newFixedThreadPool(3);
    private static final LruCache<String, Bitmap> MEMORY = new LruCache<String, Bitmap>(20 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };
    static void load(Context context, ImageView view, String local, String tmdbPath, String video, boolean wide) {
        load(context,view,local,tmdbPath,video,wide,()->{});
    }
    static void load(Context context,ImageView view,String local,String tmdbPath,String video,boolean wide,Runnable done){
        String key = local + "|" + tmdbPath + "|" + video + "|" + wide;
        view.animate().cancel();
        view.setAlpha(1f);
        view.setTag(key);
        view.setImageDrawable(null);
        Bitmap cached = MEMORY.get(key);
        if (cached != null) { view.setImageBitmap(cached); done.run();return; }
        if (local.isEmpty() && tmdbPath.isEmpty() && video.isEmpty()) {done.run();return;}
        Context app = context.getApplicationContext();
        IO.execute(() -> {
            Bitmap result = null;
            if (!local.isEmpty()) {
                try { result = fromLocal(app, Uri.parse(local), wide ? 1280 : 500); } catch (Exception ignored) {}
            }
            if (result == null) {
                String url = tmdbPath.startsWith("/") && !tmdbPath.contains("..") ?
                    FilmMetadata.IMAGE_BASE + (wide ? "w1280" : "w500") + tmdbPath : tmdbPath;
                if (FilmMetadata.isArtworkUrl(url))
                    try { result = fromNetwork(app, url); } catch (Exception ignored) {}
            }
            if (result == null && !video.isEmpty()) result = frame(app, Uri.parse(video), wide);
            if (result != null) {
                MEMORY.put(key, result);
                Bitmap ready = result;
                view.post(() -> {
                    if (key.equals(view.getTag())) {
                        view.setAlpha(0f);
                        view.setImageBitmap(ready);
                        view.animate().alpha(1f).setDuration(180).start();done.run();
                    }
                });
            }else view.post(()->{if(key.equals(view.getTag()))done.run();});
        });
    }
    private static Bitmap fromLocal(Context c, Uri uri, int target) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(in, null, o); }
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > target * 2) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) { return BitmapFactory.decodeStream(in, null, o); }
    }
    private static Bitmap fromNetwork(Context c, String url) throws Exception {
        File dir = new File(c.getCacheDir(), "artwork"); dir.mkdirs();
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(url.getBytes("UTF-8"));
        StringBuilder b = new StringBuilder(); for (byte v : hash) b.append(String.format("%02x", v & 255));
        File file = new File(dir, b.toString());
        Bitmap cached = file.exists() ? BitmapFactory.decodeFile(file.getPath()) : null;
        if (cached != null) return cached;
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(10000); conn.setReadTimeout(15000);
        File temp = File.createTempFile("art", ".part", dir);
        try {
            if (conn.getResponseCode() != 200) return null;
            try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(temp)) {
                byte[] bytes = new byte[8192]; int n, total = 0;
                while ((n = in.read(bytes)) != -1) {
                    total += n; if (total > 8_000_000) return null; out.write(bytes, 0, n);
                }
            }
            Bitmap image = BitmapFactory.decodeFile(temp.getPath());
            if (image != null) {
                temp.renameTo(file);
                File[] files = dir.listFiles();
                if (files != null && files.length > 200) {
                    java.util.Arrays.sort(files, java.util.Comparator.comparingLong(File::lastModified));
                    for (int i=0; i<files.length-200; i++) files[i].delete();
                }
            }
            return image;
        } finally { temp.delete(); conn.disconnect(); }
    }
    private static Bitmap frame(Context c, Uri uri, boolean wide) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(c, uri);
            long time = 10_000_000L;
            String duration = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (duration != null) time = Math.min(time, Math.max(0L, Long.parseLong(duration) * 500L));
            if (android.os.Build.VERSION.SDK_INT >= 27)
                return r.getScaledFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, wide ? 960 : 480, wide ? 540 : 270);
            Bitmap original = r.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (original == null) return null;
            int w = Math.min(original.getWidth(), wide ? 960 : 480);
            Bitmap small = Bitmap.createScaledBitmap(original, w, Math.max(1, original.getHeight() * w / original.getWidth()), true);
            if (original != small) original.recycle();
            return small;
        } catch (Exception ignored) { return null; }
        finally { try { r.release(); } catch (Exception ignored) {} }
    }
}
