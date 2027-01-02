package com.brouken.player;

public class FilmIdentityTest {
    private static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    public static void main(String[] args){
        String p=FilmIdentity.normalizePath("primary:Movies/Film.mkv");
        check(p.equals(FilmIdentity.normalizePath("raw:/sdcard/Movies/Film.mkv")),"primary and raw document aliases");
        check(p.equals(FilmIdentity.normalizePath("/storage/self/primary/Movies/Film.mkv")),"storage self alias");
        FilmIdentity manual=new FilmIdentity("manual",p,"","Film.mkv",1234);
        FilmIdentity tree=new FilmIdentity("tree",p,"","Film.mkv",1234);
        FilmIdentity media=new FilmIdentity("media","","content://media/external/video/media/44","Film.mkv",1234);
        FilmIdentity converted=new FilmIdentity("tree",p,"content://media/external/video/media/44","Film.mkv",1234);
        check(manual.sameFile(tree),"same physical path");
        check(media.sameFile(converted),"same MediaStore identity");
        check(manual.sameNameAndSize(media),"opaque URI with matching filename and size");
        FilmIdentity other=new FilmIdentity("other",FilmIdentity.normalizePath("primary:Other/Film.mkv"),"","Film.mkv",1234);
        check(!manual.sameFile(other)&&!manual.sameNameAndSize(other),"same name in different folders must not be merged");
        check(!media.sameNameAndSize(new FilmIdentity("wrong","p","", "Film.mkv",4321)),"different sizes");
        check(!media.sameNameAndSize(new FilmIdentity("unknown","","", "Film.mkv",-1)),"unknown size not proof");
        check(FilmAvailability.localAuthority("com.huawei.hidisk.fileprovider"),"Huawei local file provider");
        check(!FilmAvailability.localAuthority("com.google.android.apps.docs.storage"),"Cloud provider not local");
        check(FilmAvailability.staleLocalReference(true,false,false),"revoked local reference");
        check(!FilmAvailability.staleLocalReference(false,false,false),"offline volume retained");
        check(!FilmAvailability.staleLocalReference(true,true,false),"valid grant retained");
        check(!FilmAvailability.staleLocalReference(true,false,true),"tree grant retained");
        System.out.println("Film identity and availability tests passed");
    }
}
