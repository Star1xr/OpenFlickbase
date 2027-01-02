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
import android.provider.MediaStore;
import android.os.Build;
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
        final FilmIdentity identity;
        Entry(FilmIdentity identity) { this.identity=identity;this.uri=identity.uri;this.name=identity.name; }
    }
    static final class Scan {
        final List<Entry> entries=new ArrayList<>();
        boolean complete=true;
    }
    private static String documentId(Uri uri){
        try{return DocumentsContract.getDocumentId(uri);}catch(RuntimeException ignored){return "";}
    }
    private static String localPath(Uri uri){
        if("file".equals(uri.getScheme()))return FilmIdentity.normalizePath(uri.getPath());
        String authority=uri.getAuthority(),id=documentId(uri);
        if("com.android.externalstorage.documents".equals(authority)||id.startsWith("raw:")||id.startsWith("primary:")||id.startsWith("/storage/"))
            return FilmIdentity.normalizePath(id);
        return "";
    }
    static String folderPath(String value){
        if(value.isEmpty())return "";
        try{return FilmIdentity.normalizePath(DocumentsContract.getTreeDocumentId(Uri.parse(value)));}
        catch(RuntimeException ignored){return "";}
    }
    static String documentKey(String value){
        Uri uri=Uri.parse(value);String id=documentId(uri);return id.isEmpty()?value:uri.getAuthority()+":"+id;
    }
    static String key(String value) {
        Uri uri=Uri.parse(value);
        String path=localPath(uri);
        if(!path.isEmpty())return "path:"+path;
        return documentKey(value);
    }
    static FilmIdentity describe(Context context,String value,String suppliedName,long suppliedSize){
        Uri uri=Uri.parse(value);ContentResolver resolver=context.getContentResolver();
        String path=localPath(uri),media="",name=suppliedName==null?"":suppliedName;
        long size=suppliedSize;
        if(name.isEmpty()||size<=0)try(Cursor cursor=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE},null,null,null)){
            if(cursor!=null&&cursor.moveToFirst()){
                if(name.isEmpty()&&!cursor.isNull(0))name=cursor.getString(0);
                if(size<=0&&!cursor.isNull(1))size=cursor.getLong(1);
            }
        }catch(RuntimeException ignored){}
        Uri mediaUri=null;
        if("media".equals(uri.getAuthority()))mediaUri=uri;
        else if(Build.VERSION.SDK_INT>=29)try{mediaUri=MediaStore.getMediaUri(context,uri);}catch(RuntimeException ignored){}
        if(mediaUri!=null){
            media=mediaUri.toString();
            if(path.isEmpty())try(Cursor cursor=resolver.query(mediaUri,new String[]{MediaStore.MediaColumns.DATA},null,null,null)){
                if(cursor!=null&&cursor.moveToFirst())path=FilmIdentity.normalizePath(cursor.getString(0));
            }catch(RuntimeException ignored){}
        }
        // Some document providers expose _data without a MediaStore conversion.
        if(path.isEmpty())try(Cursor cursor=resolver.query(uri,new String[]{MediaStore.MediaColumns.DATA},null,null,null)){
            if(cursor!=null&&cursor.moveToFirst())path=FilmIdentity.normalizePath(cursor.getString(0));
        }catch(RuntimeException ignored){}
        if(name.isEmpty()&&!path.isEmpty())name=FilmIdentity.baseName(path);
        return new FilmIdentity(value,path,media,name,size);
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
                DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE};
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
                        else if(video(mime,name)) {
                            String value=DocumentsContract.buildDocumentUriUsingTree(tree,doc).toString();
                            result.entries.add(new Entry(describe(context,value,name,cursor.isNull(3)?-1:cursor.getLong(3))));
                        }
                    }
                } catch(RuntimeException error) {result.complete=false;}
            }
        } catch(RuntimeException error) {result.complete=false;}
        return result;
    }
    private static boolean localMissing(Uri uri){
        String authority=uri.getAuthority(),path=localPath(uri);
        if(!Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState()))return false;
        if(path.startsWith("/storage/emulated/0/"))return true;
        if(!path.isEmpty())return false; // a removable volume may be disconnected
        return "com.android.providers.media.documents".equals(authority)
            ||"com.android.providers.downloads.documents".equals(authority)||"media".equals(authority);
    }
    static Status probe(Context context, String value) {
        if (value==null || value.isEmpty()) return Status.UNAVAILABLE;
        Uri uri=Uri.parse(value);
        ContentResolver resolver=context.getContentResolver();
        try (AssetFileDescriptor descriptor=resolver.openAssetFileDescriptor(uri,"r")) {
            return descriptor==null?Status.UNAVAILABLE:Status.AVAILABLE;
        } catch(FileNotFoundException missing) {
            // A mounted local DocumentsProvider returned an explicit file-not-found result.
            // Do not keep a phantom record just because its MediaStore row is stale.
            if(localMissing(uri))return Status.MISSING;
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
        } catch(IllegalArgumentException absent) {return localMissing(uri)?Status.MISSING:Status.UNAVAILABLE;}
        catch(java.io.IOException | RuntimeException error) { return Status.UNAVAILABLE; }
    }
}
