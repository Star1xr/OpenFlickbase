package com.brouken.player;

import java.util.Locale;

final class FilmAvailability {
    static boolean localAuthority(String authority){
        if(authority==null)return false;
        String a=authority.toLowerCase(Locale.ROOT);
        return a.equals("media")||a.equals("com.android.providers.media.documents")
            ||a.equals("com.android.providers.downloads.documents")
            ||a.contains("huawei.hidisk")||a.contains("huawei.filemanager")
            ||a.contains("hihonor.filemanager")||a.contains("honor.filemanager");
    }
    static boolean staleLocalReference(boolean mounted,boolean hasReadGrant,boolean treeUri){
        return mounted&&!hasReadGrant&&!treeUri;
    }
}
