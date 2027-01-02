package com.brouken.player;

/** A physical file identity, independent of the document-picker URI used to grant access. */
final class FilmIdentity {
    final String uri, path, media, name;
    final long size;
    FilmIdentity(String uri,String path,String media,String name,long size) {
        this.uri=uri;this.path=path;this.media=media;this.name=name;this.size=size;
    }
    static String normalizePath(String value) {
        if(value==null||value.isEmpty())return "";
        String p=value.replace('\\','/');
        if(p.startsWith("raw:"))p=p.substring(4);
        if(p.startsWith("primary:"))p="/storage/emulated/0/"+p.substring(8);
        else if(p.matches("^[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}:.*"))p="/storage/"+p.replaceFirst(":","/");
        if(p.equals("/sdcard"))p="/storage/emulated/0";
        else if(p.startsWith("/sdcard/"))p="/storage/emulated/0/"+p.substring(8);
        if(p.startsWith("/storage/self/primary/"))p="/storage/emulated/0/"+p.substring(22);
        if(p.startsWith("/mnt/sdcard/"))p="/storage/emulated/0/"+p.substring(12);
        if(p.startsWith("/data/media/0/"))p="/storage/emulated/0/"+p.substring(14);
        if(!p.startsWith("/"))return "";
        while(p.contains("//"))p=p.replace("//","/");
        return p;
    }
    static String baseName(String path){
        int slash=path.lastIndexOf('/');
        return slash<0?path:path.substring(slash+1);
    }
    boolean sameFile(FilmIdentity other){
        if(other==null)return false;
        if(uri.equals(other.uri))return true;
        if(!path.isEmpty()&&!other.path.isEmpty())return path.equals(other.path);
        return !media.isEmpty()&&media.equals(other.media);
    }
    boolean sameNameAndSize(FilmIdentity other){
        if(other==null||(!path.isEmpty()&&!other.path.isEmpty()&&!path.equals(other.path)))return false;
        return !name.isEmpty()&&name.equals(other.name)&&size>0&&size==other.size;
    }
}
