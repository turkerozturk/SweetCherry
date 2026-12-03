package com.turkerozturk.richtext.editing;

/** Optional human caption after a remote URL; native paths retain spaces verbatim. */
public final class SourceNodeTitle {
    public record Parts(String location,String caption) {}
    private SourceNodeTitle() {}
    public static Parts parse(String raw) {
        if(raw==null)return new Parts(null,"");
        if(!raw.matches("(?is)^(?:https?|ftp|ftps|sftp|webdav|webdavs|feed|rss):.*"))return new Parts(raw,"");
        int split=0;while(split<raw.length()&&!Character.isWhitespace(raw.charAt(split)))split++;
        String location=raw.substring(0,split),caption=raw.substring(split).strip();
        int colon=location.indexOf(':');String scheme=location.substring(0,colon).toLowerCase(java.util.Locale.ROOT);
        if(java.util.Set.of("http","https","ftp").contains(scheme)&&!location.substring(colon+1).startsWith("//"))
            location=scheme+"://"+location.substring(colon+1);
        return new Parts(location,caption);
    }
    public static String display(String raw,boolean readOnly) {
        if(!readOnly||raw==null)return raw;
        var parts=parse(raw);if(parts.caption().isEmpty())return raw;
        try {WebFetchPreferences.bookmarkUri(parts.location());return parts.caption();}
        catch(PublicWebFetcher.Problem invalid){return raw;}
    }
}
