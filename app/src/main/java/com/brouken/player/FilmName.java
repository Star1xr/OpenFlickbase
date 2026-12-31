package com.brouken.player;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

final class FilmName {
    private static final Pattern YEAR = Pattern.compile("(?<![A-Za-z0-9])((?:19|20)\\d{2})(?![A-Za-z0-9])");
    private static final Pattern TECH = Pattern.compile("(?i)\\b(?:2160p|1080p|720p|480p|4k|uhd|web[ -]?(?:dl|rip)|blu[ -]?ray|bdrip|brrip|remux|dvdrip|h[ .]?26[45]|x26[45]|hevc|av1|ddp?[ .]?5|aac[ .]?5|10bit|hdr10|multi|dual audio|repack|proper)\\b");
    static String clean(String file) {
        String s = file.replaceFirst("(?i)\\.(mp4|mkv|webm|avi|mov|m4v|ts)$", "")
            .replaceAll("(?<=[a-z])(?=[A-Z])", " ")
            .replaceAll("[._]+", " ")
            .replaceAll("\\[[^]]*\\]", " ").replaceAll("\\([^)]*(?i:fps|1080p|2160p|x265|HEVC)[^)]*\\)", " ");
        Matcher year=YEAR.matcher(s);
        while(year.find()) if(year.start()>0 && !s.substring(0,year.start()).trim().isEmpty()) {
            if (s.substring(0,year.start()).trim().matches("\\d+")) continue;
            s=s.substring(0,year.start());break;
        }
        Matcher tech=TECH.matcher(s);if(tech.find()&&tech.start()>0)s=s.substring(0,tech.start());
        s=s.replaceFirst("(?i)\\s+(?:extended(?: cut| version| edition)?|director'?s cut|theatrical cut|unrated cut|special edition)(?:\\s.*)?$", "")
            .replaceAll("[\\[\\]()_-]", " ").replaceFirst("(?i)\\s+(?:TR|TURKISH|ENG|ENGLISH|DUAL)$", "").replaceAll("\\s+", " ").trim();
        return s.isEmpty()?file:s;
    }
    static String year(String file) {
        Matcher m=YEAR.matcher(file.replaceAll("[._-]", " "));
        String result="";
        while(m.find()) if(m.start()>0&&!file.substring(0,Math.min(m.start(),file.length())).trim().isEmpty())result=m.group(1);
        return result;
    }
    static String edition(String file) {
        String s=file.toLowerCase(Locale.ROOT).replaceAll("[._-]+"," ");
        if(s.contains("extended"))return "Extended cut";
        if(s.contains("director")&&s.contains("cut"))return "Director's cut";
        return "";
    }
    static String normalize(String s) {
        return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}","")
            .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim().replaceAll(" +"," ");
    }
    private static int distance(String a,String b){
        int[][] d=new int[a.length()+1][b.length()+1];
        for(int i=0;i<=a.length();i++)d[i][0]=i;
        for(int j=0;j<=b.length();j++)d[0][j]=j;
        for(int i=1;i<=a.length();i++)for(int j=1;j<=b.length();j++){
            d[i][j]=Math.min(Math.min(d[i-1][j]+1,d[i][j-1]+1),d[i-1][j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));
            if(i>1&&j>1&&a.charAt(i-1)==b.charAt(j-2)&&a.charAt(i-2)==b.charAt(j-1))
                d[i][j]=Math.min(d[i][j],d[i-2][j-2]+1);
        }
        return d[a.length()][b.length()];
    }
    static double score(String query,String year,String title,String resultYear) {
        String a=normalize(query), b=normalize(title);
        if(a.length()>300)a=a.substring(0,300);
        if(b.length()>300)b=b.substring(0,300);
        if(a.isEmpty()||b.isEmpty())return 0;
        String aa=a.replace(" ",""),bb=b.replace(" ","");
        double edit=1.0-distance(aa,bb)/(double)Math.max(aa.length(),bb.length());
        Set<String> at=new HashSet<>(Arrays.asList(a.split(" "))),bt=new HashSet<>(Arrays.asList(b.split(" ")));
        Set<String> common=new HashSet<>(at);common.retainAll(bt);
        double token=2.0*common.size()/(at.size()+bt.size());
        double base=aa.equals(bb)?1.0:0.8*edit+0.2*token;
        if(!year.isEmpty()&&!resultYear.isEmpty())base+=year.equals(resultYear)?0.12:-0.23;
        return base;
    }
    static List<String> queries(String title) {
        LinkedHashSet<String> q=new LinkedHashSet<>();
        if(!title.trim().isEmpty())q.add(title.trim());
        String[] words=normalize(title).split(" ");
        if(words.length>2){
            q.add(String.join(" ",Arrays.copyOfRange(words,0,Math.min(words.length,3))));
            q.add(String.join(" ",Arrays.copyOfRange(words,Math.max(0,words.length-3),words.length)));
        }
        return new ArrayList<>(q);
    }
}
