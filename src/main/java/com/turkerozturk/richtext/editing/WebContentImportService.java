package com.turkerozturk.richtext.editing;

import java.util.*;
import java.util.concurrent.Semaphore;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;
import static com.turkerozturk.richtext.editing.PublicWebFetcher.*;

/** Fetches a bounded, public, static page into an inert representation. Never writes CTB data. */
@Service
public class WebContentImportService {
    public record Result(String title,String sourceUrl,String html,Map<String,String> images,int skippedImages) { }
    private final PublicWebFetcher fetcher;
    private final EmbeddedUploadPolicy uploads;
    private final Semaphore slots=new Semaphore(2);
    public WebContentImportService(PublicWebFetcher fetcher,EmbeddedUploadPolicy uploads) {this.fetcher=fetcher;this.uploads=uploads;}
    public Result load(String url) {
        if(!slots.tryAcquire())throw new Problem("busy");
        try {return importPage(url);} catch(Problem error){throw error;}
        catch(java.io.IOException|IllegalArgumentException error){throw new Problem("network");}
        finally {slots.release();}
    }
    /** Pasted HTML is data; only its approved public image URLs are fetched. */
    public Result loadClipboard(String html) {
        if(html==null||html.length()>2_000_000)throw new Problem("large");
        if(!slots.tryAcquire())throw new Problem("busy");
        try {
            var content=Jsoup.parseBodyFragment(html).body();
            content.select("script,style,noscript,iframe,object,embed,svg,math,template,form,nav,header,footer,aside,[hidden],[aria-hidden=true]").remove();
            return sanitize(content,null,"","",System.nanoTime()+30_000_000_000L,new Budget());
        } catch(java.io.IOException|IllegalArgumentException error){throw new Problem("network");}
        finally {slots.release();}
    }
    private Result importPage(String url) throws java.io.IOException {
        long deadline=System.nanoTime()+30_000_000_000L;
        var budget=new Budget();
        var page=fetcher.fetch(url,2_000_000,deadline,budget);
        if(LocalDirectoryPreview.TYPE.equals(page.type()))return new Result("",page.uri().toString(),new String(page.bytes(),java.nio.charset.StandardCharsets.UTF_8),Map.of(),0);
        if(RasterImageNormalizer.MIME_TYPES.contains(page.type())){
            var image=RasterImageNormalizer.normalize(page.bytes(),uploads.fileBytes());
            return new Result("",page.uri().toString(),"<img data-import-image=\"image0\">",Map.of("image0","data:image/png;base64,"+Base64.getEncoder().encodeToString(image.bytes())),0);
        }
        if(Set.of("text/plain","application/xml","text/xml","application/rss+xml","application/atom+xml").contains(page.type())){
            var plain=Jsoup.parseBodyFragment("");plain.body().appendElement("pre").text(new String(page.bytes(),page.charset()==null?java.nio.charset.StandardCharsets.UTF_8:java.nio.charset.Charset.forName(page.charset())));
            return new Result("",page.uri().toString(),plain.body().html(),Map.of(),0);
        }
        if(!Set.of("text/html","application/xhtml+xml").contains(page.type()))throw new Problem("type");
        var doc=Jsoup.parse(new java.io.ByteArrayInputStream(page.bytes()),page.charset(),page.uri().toString());
        // Ignore a remote <base>: references belong to the page actually fetched.
        doc.select("base").remove();doc.setBaseUri(page.uri().toString());
        Element content=doc.selectFirst("article");if(content==null)content=doc.selectFirst("main, [role=main]");if(content==null)content=doc.body();
        content.select("script,style,noscript,iframe,object,embed,svg,math,template,form,nav,header,footer,aside,[hidden],[aria-hidden=true]").remove();
        return sanitize(content,page.uri(),doc.title().substring(0,Math.min(200,doc.title().length())),page.uri().toString(),deadline,budget);
    }
    private Result sanitize(Element content,java.net.URI base,String title,String sourceUrl,long deadline,Budget budget)throws java.io.IOException {
        int skipped=0,total=0;long pixels=0;var imagePixels=new HashMap<String,Long>();var images=new LinkedHashMap<String,String>();var cached=new HashMap<String,String>();
        for(var image:content.select("img")) {
            image.removeAttr("data-import-image");
            String source=image.attr("src");if(source.isBlank())source=image.attr("data-src");
            if(source.isBlank())source=image.attr("data-original");
            String absolute="";
            try {
                if(source.isBlank())throw new Problem("large");
                absolute=source.startsWith("data:")?source:base==null?allowedUri(source).toString():base.resolve(source).toString();
                String key=cached.get(absolute);
                if(key==null) {
                    if(total>=10_000_000||System.nanoTime()>deadline)throw new Problem("large");
                    int limit=Math.min(uploads.fileBytes(),10_000_000-total);
                    RasterImageNormalizer.Png png;
                    if(absolute.startsWith("data:"))png=RasterImageNormalizer.dataUrl(absolute,limit);
                    else {
                        var resource=fetcher.fetch(absolute,limit,deadline,budget);
                        if(!RasterImageNormalizer.MIME_TYPES.contains(resource.type())&&!resource.type().equals("application/octet-stream"))throw new Problem("type");
                        png=RasterImageNormalizer.normalize(resource.bytes(),limit);
                    }
                    total+=png.bytes().length;
                    key="image"+images.size();images.put(key,"data:image/png;base64,"+Base64.getEncoder().encodeToString(png.bytes()));cached.put(absolute,key);imagePixels.put(key,png.pixels());
                }
                if(pixels+imagePixels.get(key)>RasterImageNormalizer.TOTAL_PIXELS)throw new Problem("large");
                pixels+=imagePixels.get(key);image.attr("data-import-image",key);
            } catch(java.io.IOException|IllegalArgumentException|Problem error) {skipped++;}
            image.removeAttr("src");image.removeAttr("srcset");image.removeAttr("data-src");image.removeAttr("data-original");
            if(!image.hasAttr("data-import-image")) {
                // No remote image is left for the browser to load implicitly.
                image.replaceWith(new org.jsoup.nodes.TextNode(image.attr("alt").isBlank()?"[image]":image.attr("alt")));
            }
        }
        for(var link:content.select("a[href]")) {
            try {link.attr("href",allowedUri(base==null?link.attr("href"):base.resolve(link.attr("href")).toString()).toString());}
            catch(Problem|IllegalArgumentException error){link.removeAttr("href");}
        }
        var safe=Safelist.relaxed().addAttributes(":all","style","align").addAttributes("img","data-import-image");
        safe.removeAttributes("img","src","width","height");
        String html=Jsoup.clean(content.html(),sourceUrl,safe,new org.jsoup.nodes.Document.OutputSettings().prettyPrint(false));
        if(html.length()>2_000_000)throw new Problem("large");
        return new Result(title,sourceUrl,html,Map.copyOf(images),skipped);
    }
}
