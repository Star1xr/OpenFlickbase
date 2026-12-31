package com.brouken.player;
public class FlickNameTest {
    private static void expect(boolean okay, String name) { if(!okay) throw new AssertionError(name); }
    public static void main(String... ignored) {
        String[] files={"Spider-Man.Brand.New.Day.Extended.Cut.2026.1080p.NF.WEB-DL.MULTi.DDP5.1-AAC5.1.AV1.mkv","SpiderMan_Brand_New_Day_TR.mkv","The.Matrix.1999.1080p.BluRay.x264.mkv","1917.mkv"};
        String[] expected={"Spider Man Brand New Day","Spider Man Brand New Day","The Matrix","1917"};
        for(int i=0;i<files.length;i++){String t=FilmName.clean(files[i]);System.out.println(t);expect(t.equals(expected[i]),files[i]);}
        expect(FilmName.year(files[0]).equals("2026"),"release year");
        expect(FilmName.edition(files[0]).equals("Extended cut"),"cut");
        expect(FilmName.score("The Matrxi","1999","The Matrix","1999")>.80,"typo matching");
        expect(FilmName.score("Dune","2021","Dune","1984")<.80,"wrong remake");
        expect(FilmName.score("Spider Man Brand New Day","2026","Spider-Man: Brand New Day","2026")>1,"punctuation");
        System.out.println("Filename matching checks passed");
    }
}
