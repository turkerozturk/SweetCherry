package com.turkerozturk.richtext.editing;

import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import org.jsoup.nodes.Element;

/** Bounded, non-recursive directory metadata. No file contents, links, scripts or remote resources. */
final class LocalDirectoryPreview {
    static final String TYPE="application/x-sweetcherry-directory";
    private record Entry(String name,boolean directory,boolean available,long size,long modified){}
    private LocalDirectoryPreview(){}
    static byte[] render(Path directory,Path root,int maximum,int byteLimit,long deadline)throws java.io.IOException{
        var entries=new ArrayList<Entry>();boolean more=false;
        try(var files=Files.newDirectoryStream(directory)){
            for(Path child:files){
                if(System.nanoTime()>deadline)throw new PublicWebFetcher.Problem("timeout");
                if(entries.size()>=maximum){more=true;break;}
                boolean available=false,folder=false;long size=0,modified=0;
                try{
                    Path real=child.toRealPath();
                    if(real.startsWith(root)){
                        var attributes=Files.readAttributes(real,BasicFileAttributes.class);
                        available=attributes.isDirectory()||attributes.isRegularFile();folder=attributes.isDirectory();size=attributes.size();modified=attributes.lastModifiedTime().toMillis();
                    }
                }catch(java.io.IOException|SecurityException ignored){}
                entries.add(new Entry(child.getFileName().toString(),folder,available,size,modified));
            }
        }
        entries.sort(Comparator.comparing(Entry::directory).reversed().thenComparing(Entry::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::name));
        var messages=ResourceBundle.getBundle("messages",org.springframework.context.i18n.LocaleContextHolder.getLocale());
        var document=org.jsoup.Jsoup.parseBodyFragment("");document.outputSettings().prettyPrint(false);
        document.body().appendElement("h2").text(messages.getString("localFiles.directory"));
        document.body().appendElement("p").text(directory.toString());
        Element table=document.body().appendElement("table"),header=table.appendElement("thead").appendElement("tr");
        for(String key:List.of("name","type","bytes","modified"))header.appendElement("th").text(messages.getString("localFiles."+key));
        var body=table.appendElement("tbody");var format=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for(var entry:entries){
            var row=body.appendElement("tr");row.appendElement("td").text(entry.name());
            row.appendElement("td").text(messages.getString("localFiles."+(!entry.available()?"unavailable":entry.directory()?"folder":"file")));
            row.appendElement("td").text(!entry.available()||entry.directory()?"—":Long.toString(entry.size()));
            row.appendElement("td").text(!entry.available()?"—":Instant.ofEpochMilli(entry.modified()).atZone(ZoneId.systemDefault()).format(format));
        }
        if(entries.isEmpty())document.body().appendElement("p").text(messages.getString("localFiles.empty"));
        if(more)document.body().appendElement("p").text(java.text.MessageFormat.format(messages.getString("localFiles.truncated"),maximum));
        byte[] bytes=document.body().html().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if(bytes.length>byteLimit)throw new PublicWebFetcher.Problem("large");
        return bytes;
    }
}
