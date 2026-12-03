package com.turkerozturk.richtext.editing;

/** Explicit source | caption syntax, with legacy whitespace captions for remote URLs only. */
public final class SourceNodeTitle {
    public record Parts(String location,String caption) {}
    private SourceNodeTitle() {}
    public static Parts parse(String raw) {
        if(raw==null)return new Parts(null,"");
        String location=raw,caption="";
        var separator=java.util.regex.Pattern.compile("\\s+\\|\\s+").matcher(raw);
        if(separator.find()){
            location=raw.substring(0,separator.start());caption=raw.substring(separator.end()).strip();
        }else if(raw.matches("(?is)^(?:https?|ftp|ftps|sftp|webdav|webdavs|feed|rss):.*")){
            // Old remote titles remain readable. Spaces in file URLs/native paths are never separators.
            int split=0;while(split<raw.length()&&!Character.isWhitespace(raw.charAt(split)))split++;
            location=raw.substring(0,split);caption=raw.substring(split).strip();
        }
        if(!location.matches("(?is)^(?:https?|ftp):.*"))return new Parts(location,caption);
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
