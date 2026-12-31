package com.brouken.player;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

final class FilmMetadata {
    private static final String BASE = "https://v3-cinemeta.strem.io/";
    static final String IMAGE_BASE = "https://image.tmdb.org/t/p/";
    static List<JSONObject> search(String title) throws Exception {
        JSONObject response=get("catalog/movie/top/search="+URLEncoder.encode(title,"UTF-8").replace("+","%20")+".json");
        List<JSONObject> results=new ArrayList<>();
        JSONArray array=response.optJSONArray("metas");
        if(array!=null)for(int i=0;i<Math.min(array.length(),30);i++){
            JSONObject data=array.optJSONObject(i);if(data!=null&&data.optString("id").matches("tt[0-9]+"))results.add(data);
        }
        return results;
    }
    static List<JSONObject> candidates(String title,String year) throws Exception {
        LinkedHashMap<String,JSONObject> unique=new LinkedHashMap<>();
        for(String query:FilmName.queries(title)){
            for(JSONObject item:search(query))unique.putIfAbsent(item.optString("id"),item);
            List<JSONObject> sorted=rank(new ArrayList<>(unique.values()),title,year);
            if(automatic(sorted,title,year)!=null) return sorted;
        }
        return rank(new ArrayList<>(unique.values()),title,year);
    }
    static List<JSONObject> rank(List<JSONObject> results,String title,String year) {
        results.sort((a,b)->Double.compare(FilmName.score(title,year,name(b),year(b)),FilmName.score(title,year,name(a),year(a))));
        return results;
    }
    static JSONObject automatic(List<JSONObject> results,String title,String year) {
        if(results.isEmpty())return null;
        JSONObject best=results.get(0);
        double score=FilmName.score(title,year,name(best),year(best));
        double runner=results.size()>1?FilmName.score(title,year,name(results.get(1)),year(results.get(1))):0;
        if(!year.isEmpty()&&!year(best).isEmpty()&&!year.equals(year(best)))return null;
        return score>=0.80 && score-runner>=0.075 ? best:null;
    }
    static String name(JSONObject data){return data.optString("name",data.optString("title",""));}
    static String year(JSONObject data){
        String y=data.optString("releaseInfo",data.optString("year",""));
        return y.length()>=4&&y.substring(0,4).matches("[0-9]{4}")?y.substring(0,4):"";
    }
    static JSONObject details(String id) throws Exception {
        if(!id.matches("tt[0-9]+"))throw new java.io.IOException("Invalid movie ID");
        JSONObject meta=get("meta/movie/"+id+".json").optJSONObject("meta");
        if(meta==null)throw new java.io.IOException("No metadata");
        return meta;
    }
    static JSONArray genres(JSONObject data){
        JSONArray result=new JSONArray();java.util.LinkedHashSet<String> names=new java.util.LinkedHashSet<>();
        JSONArray raw=data.optJSONArray("genres");if(raw==null)raw=data.optJSONArray("genre");
        if(raw!=null)for(int i=0;i<raw.length();i++){String genre=raw.optString(i,"").trim();if(!genre.isEmpty()&&genre.length()<=45)names.add(genre);}
        for(String name:names)result.put(name);return result;
    }
    static List<String> genreList(JSONObject film){
        List<String> out=new ArrayList<>();JSONArray array=genres(film);for(int i=0;i<array.length();i++)out.add(array.optString(i));return out;
    }
    static String image(JSONObject data,String field) {
        String url=data.optString(field,"");
        if(url.startsWith("https://images.metahub.space/poster/small/"))url=url.replace("/poster/small/","/poster/medium/");
        return isArtworkUrl(url)?url:"";
    }
    static boolean isArtworkUrl(String url) {
        if(url==null||url.length()>2048)return false;
        try{
            URL parsed=new URL(url);
            String host=parsed.getHost();
            return "https".equals(parsed.getProtocol()) && parsed.getUserInfo()==null &&
                (host.equals("images.metahub.space")||host.equals("image.tmdb.org")||host.equals("m.media-amazon.com")||host.equals("ia.media-imdb.com"));
        }catch(Exception e){return false;}
    }
    private static JSONObject get(String path)throws Exception{
        HttpURLConnection conn=(HttpURLConnection)new URL(BASE+path).openConnection();
        conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(12000);
        conn.setRequestProperty("Accept","application/json");
        conn.setRequestProperty("User-Agent","OpenFlickbase/0.4.0");
        try{
            if(conn.getResponseCode()!=200)throw new java.io.IOException("Metadata unavailable: "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>2_000_000)throw new java.io.IOException("Response too large");out.write(buf,0,n);}
                return new JSONObject(out.toString("UTF-8"));
            }
        }finally{conn.disconnect();}
    }
}
