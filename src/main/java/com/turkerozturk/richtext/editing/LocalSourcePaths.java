package com.turkerozturk.richtext.editing;

import java.net.URI;
import java.nio.file.*;

/** Local path syntax shared by title URLs and the administrator's permitted directory. */
final class LocalSourcePaths {
    private LocalSourcePaths(){}
    static String normalize(String value){
        if(value==null)return null;
        if(value.startsWith("\\\\")||value.startsWith("//"))throw new IllegalArgumentException("Remote file authorities are not supported");
        if(value.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid local path");
        try{
            if(value.matches("^[A-Za-z]:[\\\\/].*"))return new URI("file","","/"+value.replace('\\','/'),null).toASCIIString();
            if(value.startsWith("/"))return new URI("file","",value,null).toASCIIString();
            if(value.regionMatches(true,0,"file:",0,5))return URI.create(value.replace(" ","%20")).toASCIIString();
            return value;
        }catch(java.net.URISyntaxException invalid){throw new IllegalArgumentException("Invalid local path",invalid);}
    }
    static Path root(String value)throws java.io.IOException{
        String normalized=normalize(value);
        Path path;
        if(normalized!=null&&normalized.regionMatches(true,0,"file:",0,5)){
            try{path=Path.of(WebFetchPreferences.bookmarkUri(normalized));}catch(PublicWebFetcher.Problem invalid){throw new java.io.IOException("Invalid file root",invalid);}
        }
        else {
            if(normalized!=null&&normalized.matches("^[A-Za-z][A-Za-z0-9+.-]*:.*"))throw new java.io.IOException("File root must be local");
            path=Path.of(value==null||value.isBlank()?"":value);
        }
        path=path.toAbsolutePath().toRealPath();
        if(!Files.isDirectory(path))throw new java.io.IOException("File root must be a directory");
        return path;
    }
}
