package com.turkerozturk.pdf;

import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.w3c.dom.*;

/** Small document model shared by DOCX/ODT; input is already offline, sanitized PDF XHTML. */
final class OfficeContent {
    sealed interface Block permits Paragraph, Table {}
    record Paragraph(List<Run> runs, String align, int heading, boolean pageBreak) implements Block {}
    record Table(List<List<Cell>> rows) implements Block {}
    record Cell(List<Block> blocks, int columns, int rowSpan, boolean header) {}
    record Run(String text, Map<String,String> style, String href, byte[] image, double width, double height, String bookmark) {}
    final List<Block> blocks;
    final Map<String,String> bookmarks=new LinkedHashMap<>();
    final String title;
    final String filename;
    final Map<String,String> metadata=new HashMap<>();
    private final Map<String,byte[]> symbols=new HashMap<>();
    private final Map<String,Font> fonts=new HashMap<>();
    private boolean nextPage;
    private List<Run> current;
    private String alignment="left";
    private int heading;
    private int cells;
    private final boolean monochrome;
    private OfficeContent(Document document) {
        monochrome="true".equals(document.getDocumentElement().getAttribute("data-symbols-monochrome"));
        PdfInlineSymbols.apply(document);
        var all=document.getElementsByTagName("*");
        for(int i=0;i<all.getLength();i++) {
            var element=(Element)all.item(i);
            if(element.hasAttribute("id")) bookmarks.computeIfAbsent(element.getAttribute("id"),id->"scb"+bookmarks.size());
        }
        String header="";
        for(int i=0;i<all.getLength();i++)if(((Element)all.item(i)).getAttribute("class").equals("pdf-header"))header=all.item(i).getTextContent();
        filename=header;
        var titles=document.getElementsByTagName("title");
        title=titles.getLength()==0?"":titles.item(0).getTextContent();
        var metas=document.getElementsByTagName("meta");
        for(int i=0;i<metas.getLength();i++) {
            var meta=(Element)metas.item(i); metadata.put(meta.getAttribute("name"),meta.getAttribute("content"));
        }
        var output=new ArrayList<Block>();
        walk(document.getElementsByTagName("body").item(0),new HashMap<>(),null,output,0);
        flush(output,false); blocks=output;
    }
    static OfficeContent from(Document document) { return new OfficeContent(document); }
    private void flush(List<Block> output,boolean empty) {
        if(current!=null && (!current.isEmpty()||empty)) {
            output.add(new Paragraph(List.copyOf(current),alignment,heading,nextPage)); nextPage=false;
        }
        current=null; alignment="left"; heading=0;
    }
    private void add(Run run) { if(current==null) current=new ArrayList<>(); current.add(run); }
    private void walk(Node node,Map<String,String> inherited,String href,List<Block> output,int depth) {
        if(depth>256) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
        if(node instanceof Text text) {
            if(!text.getData().isEmpty()) add(new Run(text.getData(),inherited,href,null,0,0,null));
            return;
        }
        if(!(node instanceof Element element)) return;
        String tag=element.getLocalName()==null?element.getTagName():element.getLocalName();
        if(Set.of("head","script","style","iframe","object","embed").contains(tag)) return;
        if(element.getAttribute("class").contains("pdf-header")) return;
        Map<String,String> style=new HashMap<>(inherited);
        for(String part:element.getAttribute("style").split(";")) {
            String[] pair=part.split(":",2); if(pair.length==2) style.put(pair[0].strip(),pair[1].strip().replace("'",""));
        }
        if(Set.of("b","strong","th").contains(tag)) style.put("font-weight","bold");
        if(Set.of("i","em").contains(tag)) style.put("font-style","italic");
        if(tag.equals("u")) style.put("text-decoration","underline");
        if(Set.of("s","del","strike").contains(tag)) style.put("text-decoration","line-through");
        if(Set.of("code","pre").contains(tag)||element.getAttribute("class").contains("pdf-fragment-pre")) style.put("font-family","Liberation Mono");
        if(tag.equals("sup")||tag.equals("sub")) style.put("vertical-align",tag);
        if(tag.equals("a")) {
            href=safeLink(element.getAttribute("href"));
            if(href!=null) {style.putIfAbsent("color",monochrome?"#111111":"#3584e4");style.put("text-decoration",style.getOrDefault("text-decoration","")+" underline");}
        }
        boolean block=Set.of("div","p","pre","h1","h2","h3","h4","h5","h6","li","blockquote").contains(tag);
        if(block||tag.equals("table")) flush(output,false);
        if(element.getAttribute("style").contains("page-break-before:always")) {flush(output,false);nextPage=true;}
        if(block) {
            alignment=style.getOrDefault("text-align","left");
            String level=element.getAttribute("data-pdf-bookmark");
            if(level.matches("[1-9][0-9]*")) heading=Math.min(9,Integer.parseInt(level));
            else if(tag.matches("h[1-6]")) heading=Integer.parseInt(tag.substring(1));
            if(style.getOrDefault("font-size","").equals("0")) heading=0;
            if(heading>0) { style.putIfAbsent("font-weight","bold");style.putIfAbsent("font-size",Math.max(12,22-heading*2)+"pt"); }
        }
        String bookmark=bookmarks.get(element.getAttribute("id"));
        if(bookmark!=null) add(new Run("",style,null,null,0,0,bookmark));
        if(tag.equals("table")) {
            if(nextPage&&current==null)current=new ArrayList<>();
            flush(output,nextPage); output.add(table(element,style,depth));return;
        }
        if(current==null&&style.containsKey("text-align"))alignment=style.get("text-align");
        if(tag.equals("br")) { add(new Run("\n",style,href,null,0,0,null)); return; }
        if(tag.equals("hr")) { add(new Run("────────",style,null,null,0,0,null));flush(output,false);return; }
        if(tag.equals("img")) {
            String src=element.getAttribute("src");
            if(src.startsWith("data:image/png;base64,")) add(new Run(element.getAttribute("alt"),style,href,
                    Base64.getDecoder().decode(src.substring(22)),size(style.get("width"),96),size(style.get("height"),96),null));
            else add(new Run("[Image not embedded]",style,null,null,0,0,null));
            return;
        }
        String family=style.getOrDefault("font-family","");
        if(family.matches("SC (solid|regular|brands)")) {
            String glyph=element.getTextContent();
            byte[] image=symbols.computeIfAbsent(family+glyph+style.getOrDefault("color","#111111"),key->symbol(family,glyph,style));
            add(new Run("",style,href,image,16,16,null)); return;
        }
        if(tag.equals("li")) {
            String marker="• ";
            if(element.getParentNode() instanceof Element parent&&parent.getTagName().equals("ol")) {
                int index=1;for(Node previous=element.getPreviousSibling();previous!=null;previous=previous.getPreviousSibling())
                    if(previous instanceof Element item&&item.getTagName().equals("li")) index++;
                marker=index+". ";
            }
            add(new Run(marker,style,null,null,0,0,null));
        }
        boolean leafBlock=block&&element.getChildNodes().getLength()==0;
        for(Node child=element.getFirstChild();child!=null;child=child.getNextSibling()) walk(child,style,href,output,depth+1);
        if(block) {
            if(leafBlock&&current==null) current=new ArrayList<>();
            flush(output,leafBlock);
        }
    }
    private Table table(Element element,Map<String,String> style,int depth) {
        var rows=new ArrayList<List<Cell>>();
        var descendants=element.getElementsByTagName("tr");
        for(int r=0;r<descendants.getLength();r++) {
            var row=(Element)descendants.item(r);
            Node owner=row.getParentNode();while(owner instanceof Element parent&&!parent.getTagName().equals("table")) owner=owner.getParentNode();
            if(owner!=element) continue;
            var columns=new ArrayList<Cell>();
            for(Node child=row.getFirstChild();child!=null;child=child.getNextSibling()) {
                if(!(child instanceof Element cell)||!Set.of("td","th").contains(cell.getTagName())) continue;
                if(++cells>100_000) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
                var content=new ArrayList<Block>();
                walk(cell,style,null,content,depth+1);flush(content,true);
                if(content.isEmpty()) content.add(new Paragraph(List.of(),"left",0,false));
                columns.add(new Cell(content,span(cell,"colspan"),span(cell,"rowspan"),cell.getTagName().equals("th")));
            }
            if(!columns.isEmpty()) rows.add(columns);
        }
        return new Table(rows);
    }
    private int span(Element cell,String attribute) {
        try {return Math.max(1,Math.min(1000,Integer.parseInt(cell.getAttribute(attribute))));}catch(NumberFormatException absent){return 1;}
    }
    private String safeLink(String href) {
        if(href.startsWith("#")) {String id=bookmarks.get(href.substring(1)); return id==null?null:"#"+id;}
        try {var uri=java.net.URI.create(href);if(Set.of("http","https").contains(Objects.toString(uri.getScheme(),"").toLowerCase(Locale.ROOT))&&uri.getHost()!=null&&uri.getUserInfo()==null)return href;}
        catch(IllegalArgumentException invalid) { /* Inert link. */ }
        return null;
    }
    static double size(String value,double fallback) {
        if(value==null)return fallback;
        try {double n=Double.parseDouble(value.replaceAll("[^0-9.]",""));return Math.max(1,Math.min(2000,value.endsWith("em")?n*16:value.endsWith("pt")?n*4/3:n));}
        catch(NumberFormatException invalid){return fallback;}
    }
    private byte[] symbol(String family,String glyph,Map<String,String> style) {
        try {
            Font font=fonts.get(family);
            if(font==null) {
                try(var in=OfficeContent.class.getResourceAsStream("/symbols/fa-"+family.substring(3)+".ttf")) {
                    if(in==null)throw new IllegalStateException("Missing symbol font");font=Font.createFont(Font.TRUETYPE_FONT,in).deriveFont(48f);fonts.put(family,font);
                }
            }
            var bitmap=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);var graphics=bitmap.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                graphics.setFont(font);String rgb=rgb(style.get("color"));graphics.setColor(new java.awt.Color(Integer.parseInt(rgb==null?"111111":rgb,16)));
                var metrics=graphics.getFontMetrics();graphics.drawString(glyph,(64-metrics.stringWidth(glyph))/2,(64-metrics.getHeight())/2+metrics.getAscent());
            }finally{graphics.dispose();}
            var out=new ByteArrayOutputStream();ImageIO.write(bitmap,"png",out);return out.toByteArray();
        }catch(Exception error){throw new IllegalStateException("Cannot render inline symbol",error);}
    }
    static String rgb(String value) {
        if(value==null)return null;value=value.strip().toLowerCase(Locale.ROOT);
        if(value.matches("#[a-f0-9]{6}"))return value.substring(1);
        if(value.matches("#[a-f0-9]{3}"))return ""+value.charAt(1)+value.charAt(1)+value.charAt(2)+value.charAt(2)+value.charAt(3)+value.charAt(3);
        var named=org.xhtmlrenderer.css.parser.property.Conversions.getColor(value);
        return named==null||named.getAlpha()==0?null:String.format(Locale.ROOT,"%02x%02x%02x",named.getRed(),named.getGreen(),named.getBlue());
    }
}
