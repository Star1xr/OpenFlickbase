package com.brouken.player;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.DocumentsContract;
import java.io.FileNotFoundException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Read-only SAF access. Never delete files or assume a disconnected provider is empty. */
final class FilmFiles {
    enum Status { AVAILABLE, MISSING, UNAVAILABLE }
    static final class Entry {
        final String uri, name;
        Entry(String uri, String name) { this.uri=uri; this.name=name; }
    }
    static final class Scan {
        final List<Entry> entries=new ArrayList<>();
        boolean complete=true;
    }
    static String key(String value) {
        Uri uri=Uri.parse(value);
        try {
            if ("content".equals(uri.getScheme()))
                return uri.getAuthority()+":"+DocumentsContract.getDocumentId(uri);
        } catch (RuntimeException ignored) {}
        return value;
    }
    static boolean video(String mime, String name) {
        if (mime!=null && mime.startsWith("video/")) return true;
        return name!=null && name.toLowerCase(Locale.ROOT).matches(".*\\.(mp4|mkv|webm|avi|mov|m4v|mpg|mpeg|ts|m2ts|mts|3gp|flv|wmv|vob|ogv|asf)$");
    }
    static Scan scan(Context context, String folder) {
        Scan result=new Scan();
        if (folder.isEmpty()) return result;
        try {
            Uri tree=Uri.parse(folder);
            ContentResolver resolver=context.getContentResolver();
            ArrayDeque<String> todo=new ArrayDeque<>();
            HashSet<String> visited=new HashSet<>();
            todo.add(DocumentsContract.getTreeDocumentId(tree));
            String[] cols={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE};
            while (!todo.isEmpty()) {
                if(Thread.currentThread().isInterrupted()){result.complete=false;break;}
                String id=todo.removeFirst();
                if (!visited.add(id)) continue;
                Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,id);
                try (Cursor cursor=resolver.query(children,cols,null,null,null)) {
                    if (cursor==null) { result.complete=false; continue; }
                    Bundle extras=cursor.getExtras();
                    if(extras!=null&&(extras.getBoolean(DocumentsContract.EXTRA_LOADING,false)||extras.containsKey(DocumentsContract.EXTRA_ERROR)))result.complete=false;
                    while(cursor.moveToNext()) {
                        String doc=cursor.getString(0),name=cursor.getString(1),mime=cursor.getString(2);
                        if(doc==null || doc.isEmpty()) continue;
                        if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) todo.add(doc);
                        else if(video(mime,name)) result.entries.add(new Entry(
                            DocumentsContract.buildDocumentUriUsingTree(tree,doc).toString(),name==null?doc:name));
                    }
                } catch(RuntimeException error) {result.complete=false;}
            }
        } catch(RuntimeException error) {result.complete=false;}
        return result;
    }
    static Status probe(Context context, String value) {
        if (value==null || value.isEmpty()) return Status.UNAVAILABLE;
        Uri uri=Uri.parse(value);
        ContentResolver resolver=context.getContentResolver();
        try (AssetFileDescriptor descriptor=resolver.openAssetFileDescriptor(uri,"r")) {
            return descriptor==null?Status.UNAVAILABLE:Status.AVAILABLE;
        } catch(FileNotFoundException missing) {
            // Opening alone cannot tell a deleted film from an offline provider.
            try (Cursor cursor=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
                if(cursor!=null && !cursor.moveToFirst()) {
                    Bundle extras=cursor.getExtras();
                    if(extras==null||(!extras.getBoolean(DocumentsContract.EXTRA_LOADING,false)&&!extras.containsKey(DocumentsContract.EXTRA_ERROR)))return Status.MISSING;
                }
            } catch(IllegalArgumentException absent) {
                // ExternalStorageProvider reports a removed document as an illegal ID.
                try {
                    String id=DocumentsContract.getDocumentId(uri);
                    if("com.android.externalstorage.documents".equals(uri.getAuthority())
                        && id.startsWith("primary:") && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState()))
                        return Status.MISSING;
                } catch(RuntimeException ignored) {}
            } catch(RuntimeException ignored) {}
            return Status.UNAVAILABLE;
        } catch(java.io.IOException | RuntimeException error) { return Status.UNAVAILABLE; }
    }
}
