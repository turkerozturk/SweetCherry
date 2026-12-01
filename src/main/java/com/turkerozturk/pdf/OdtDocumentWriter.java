package com.turkerozturk.pdf;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** ODF 1.3 text package; all paths are generated and all images are embedded PNGs. */
final class OdtDocumentWriter {
    private static final String NS="""
        xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0"
        xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0"
        xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0"
        xmlns:table="urn:oasis:names:tc:opendocument:xmlns:table:1.0"
        xmlns:draw="urn:oasis:names:tc:opendocument:xmlns:drawing:1.0"
        xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0"
        xmlns:xlink="http://www.w3.org/1999/xlink"
        xmlns:svg="urn:oasis:names:tc:opendocument:xmlns:svg-compatible:1.0"
        xmlns:dc="http://purl.org/dc/elements/1.1/"
        xmlns:meta="urn:oasis:names:tc:opendocument:xmlns:meta:1.0"
        office:version="1.3"
        """;
    private final OfficeContent content;
    private final PdfExportOptions options;
    private final Map<String,String> styles=new LinkedHashMap<>();
    private final Map<String,byte[]> pictures=new LinkedHashMap<>();
    private final Map<String,String> pictureHashes=new HashMap<>();
    private int frames,tables,tableCells;
    OdtDocumentWriter(OfficeContent content,PdfExportOptions options){this.content=content;this.options=options;}
    byte[] write()throws IOException {
        String body=blocks(content.blocks);
        var automatic=new StringBuilder();styles.forEach((xml,name)->automatic.append(xml.replace("$NAME",name)));
        String document="<?xml version=\"1.0\" encoding=\"UTF-8\"?><office:document-content "+NS+"><office:automatic-styles>"+automatic
                +"</office:automatic-styles><office:body><office:text>"+body+"</office:text></office:body></office:document-content>";
        var files=new LinkedHashMap<String,byte[]>();files.put("content.xml",bytes(document));files.put("styles.xml",bytes(stylesDocument()));
        files.put("meta.xml",bytes(metadata()));files.putAll(pictures);
        var manifest=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><manifest:manifest xmlns:manifest=\"urn:oasis:names:tc:opendocument:xmlns:manifest:1.0\" manifest:version=\"1.3\">")
                .append("<manifest:file-entry manifest:full-path=\"/\" manifest:media-type=\"").append(OfficeFormat.ODT.mediaType()).append("\" manifest:version=\"1.3\"/>");
        files.forEach((path,data)->manifest.append("<manifest:file-entry manifest:full-path=\"").append(path).append("\" manifest:media-type=\"").append(path.endsWith(".png")?"image/png":"text/xml").append("\"/>"));
        manifest.append("</manifest:manifest>");files.put("META-INF/manifest.xml",bytes(manifest.toString()));
        try(var out=new ByteArrayOutputStream();var zip=new ZipOutputStream(out,StandardCharsets.UTF_8)) {
            // ODF requires mimetype first, uncompressed, without extra fields.
            byte[] mime=bytes(OfficeFormat.ODT.mediaType());var crc=new CRC32();crc.update(mime);
            var first=new ZipEntry("mimetype");first.setMethod(ZipEntry.STORED);first.setSize(mime.length);first.setCompressedSize(mime.length);first.setCrc(crc.getValue());
            zip.putNextEntry(first);zip.write(mime);zip.closeEntry();
            for(var file:files.entrySet()){zip.putNextEntry(new ZipEntry(file.getKey()));zip.write(file.getValue());zip.closeEntry();}
            zip.finish();return out.toByteArray();
        }
    }
    private String style(String xml) { return styles.computeIfAbsent(xml,key->"S"+styles.size()); }
    private String blocks(List<OfficeContent.Block> blocks) {
        var out=new StringBuilder();for(var block:blocks) {
            if(block instanceof OfficeContent.Paragraph line)out.append(paragraph(line));
            else if(block instanceof OfficeContent.Table table)out.append(table(table));
        }return out.toString();
    }
    private String paragraph(OfficeContent.Paragraph line) {
        String alignment=Set.of("left","center","right","justify").contains(line.align())?line.align():"left";
        String name=style("<style:style style:name=\"$NAME\" style:family=\"paragraph\" style:parent-style-name=\"Standard\"><style:paragraph-properties fo:margin-top=\"0cm\" fo:margin-bottom=\"0cm\" fo:text-align=\""+alignment+"\""+(line.pageBreak()?" fo:break-before=\"page\"":"")+"/></style:style>");
        boolean heading=options.outline()&&line.heading()>0;String tag=heading?"text:h":"text:p";
        var out=new StringBuilder("<"+tag+" text:style-name=\""+name+"\""+(heading?" text:outline-level=\""+line.heading()+"\"":"")+">");
        for(var run:line.runs()) {
            if(run.bookmark()!=null) {out.append("<text:bookmark text:name=\"").append(run.bookmark()).append("\"/>");continue;}
            String rgb=OfficeContent.rgb(run.style().get("color")),bg=OfficeContent.rgb(run.style().get("background-color"));
            var properties=new StringBuilder();var s=run.style();
            properties.append(" fo:font-family=\"").append(escape(s.getOrDefault("font-family","Liberation Sans"))).append("\"");
            properties.append(" fo:font-size=\"").append(number(OfficeContent.size(s.get("font-size"),14.6667)*.75)).append("pt\"");
            properties.append(" fo:font-weight=\"").append(Set.of("bold","700","800","900").contains(s.getOrDefault("font-weight",""))?"bold":"normal").append("\"");
            properties.append(" fo:font-style=\"").append(s.getOrDefault("font-style","").equals("italic")?"italic":"normal").append("\"");
            if(rgb!=null)properties.append(" fo:color=\"#").append(rgb).append("\"");
            if(bg!=null)properties.append(" fo:background-color=\"#").append(bg).append("\"");
            String decoration=s.getOrDefault("text-decoration","");
            if(decoration.contains("underline"))properties.append(" style:text-underline-style=\"solid\" style:text-underline-width=\"auto\"");
            if(decoration.contains("line-through"))properties.append(" style:text-line-through-style=\"solid\"");
            String vertical=s.getOrDefault("vertical-align","");
            if(Set.of("sup","super","sub").contains(vertical))properties.append(" style:text-position=\"").append(vertical.equals("sub")?"sub":"super").append(" 58%\"");
            String textStyle=style("<style:style style:name=\"$NAME\" style:family=\"text\"><style:text-properties"+properties+"/></style:style>");
            if(run.href()!=null)out.append("<text:a xlink:type=\"simple\" xlink:href=\"").append(escape(run.href())).append("\">");
            out.append("<text:span text:style-name=\"").append(textStyle).append("\">");
            if(run.image()!=null) {
                String image=picture(run.image());
                out.append("<draw:frame draw:name=\"Image").append(++frames).append("\" text:anchor-type=\"as-char\" svg:width=\"").append(number(run.width()*2.54/96)).append("cm\" svg:height=\"").append(number(run.height()*2.54/96)).append("cm\"><draw:image xlink:href=\"").append(image).append("\" xlink:type=\"simple\" xlink:show=\"embed\" xlink:actuate=\"onLoad\"/></draw:frame>");
            }else out.append(text(run.text()));
            out.append("</text:span>");if(run.href()!=null)out.append("</text:a>");
        }
        return out.append("</").append(tag).append(">\n").toString();
    }
    private String table(OfficeContent.Table table) {
        String tableStyle=style("<style:style style:name=\"$NAME\" style:family=\"table\"><style:table-properties table:align=\"margins\"/></style:style>");
        String cellStyle=style("<style:style style:name=\"$NAME\" style:family=\"table-cell\"><style:table-cell-properties fo:border=\"0.5pt solid #aaaaaa\" fo:padding=\"0.08cm\"/></style:style>");
        var out=new StringBuilder("<table:table table:name=\"Table"+(++tables)+"\" table:style-name=\""+tableStyle+"\">");
        var rows=new StringBuilder();var active=new TreeMap<Integer,Span>();int maximum=1;
        for(var row:table.rows()) {
            rows.append("<table:table-row>");int column=0,index=0;var next=new TreeMap<Integer,Span>();
            while(index<row.size()||!active.isEmpty()) {
                if(column>=1000||++tableCells>100_000)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
                // Malformed HTML can overlap a prior rowspan with a new colspan.
                // Discard covered continuations rather than waiting for a column already passed.
                active.headMap(column).clear();
                var continuation=active.remove(column);
                if(continuation!=null) {
                    rows.append("<table:covered-table-cell/>".repeat(continuation.columns()));
                    if(continuation.remaining()>1)next.put(column,new Span(continuation.columns(),continuation.remaining()-1));
                    tableCells+=continuation.columns()-1;
                        if(tableCells>100_000)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
                        column+=continuation.columns();continue;
                }
                if(index>=row.size()) {if(active.isEmpty())break;rows.append("<table:table-cell><text:p/></table:table-cell>");column++;continue;}
                var cell=row.get(index++);rows.append("<table:table-cell table:style-name=\"").append(cellStyle).append("\"");
                if(cell.columns()>1)rows.append(" table:number-columns-spanned=\"").append(cell.columns()).append("\"");
                if(cell.rowSpan()>1) {rows.append(" table:number-rows-spanned=\"").append(cell.rowSpan()).append("\"");next.put(column,new Span(cell.columns(),cell.rowSpan()-1));}
                rows.append(">").append(blocks(cell.blocks())).append("</table:table-cell>");
                if(cell.columns()>1)rows.append("<table:covered-table-cell/>".repeat(cell.columns()-1));column+=cell.columns();tableCells+=cell.columns()-1;
                if(column>1000||tableCells>100_000)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
            }
            maximum=Math.max(maximum,column);active=next;rows.append("</table:table-row>");
        }
        out.append("<table:table-column table:number-columns-repeated=\"").append(maximum).append("\"/>");
        return out.append(rows).append("</table:table>").toString();
    }
    private record Span(int columns,int remaining) {}
    private String picture(byte[] data) {
        try {
            String hash=HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(data));
            return pictureHashes.computeIfAbsent(hash,key->{String path="Pictures/image"+pictures.size()+".png";pictures.put(path,data);return path;});
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private String stylesDocument() {
        double width=options.paper().equals("A4")?21:21.59,height=options.paper().equals("A4")?29.7:27.94;
        if(options.orientation().equals("landscape")){double swap=width;width=height;height=swap;}
        String header=options.filenameHeader()?"<style:header><text:p>"+text(content.filename.replaceFirst("\\.pdf$",".odt"))+"</text:p></style:header>":"";
        String footer=options.pageNumbers()?"<style:footer><text:p><text:page-number text:select-page=\"current\">1</text:page-number> / <text:page-count>1</text:page-count></text:p></style:footer>":"";
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><office:document-styles "+NS+"><office:styles><style:default-style style:family=\"paragraph\"><style:text-properties fo:font-family=\"Liberation Sans\" fo:font-size=\"11pt\"/></style:default-style><style:style style:name=\"Standard\" style:family=\"paragraph\" style:class=\"text\"/></office:styles><office:automatic-styles><style:page-layout style:name=\"Page\"><style:page-layout-properties fo:page-width=\""+number(width)+"cm\" fo:page-height=\""+number(height)+"cm\" style:print-orientation=\""+options.orientation()+"\" fo:margin=\"1.8cm\"/></style:page-layout></office:automatic-styles><office:master-styles><style:master-page style:name=\"Standard\" style:page-layout-name=\"Page\">"+header+footer+"</style:master-page></office:master-styles></office:document-styles>";
    }
    private String metadata() {
        var meta=new StringBuilder();if(options.metadata()) {
            meta.append("<meta:generator>SweetCherry</meta:generator><dc:title>").append(escape(content.title)).append("</dc:title>");
            for(String key:List.of("sc-source-name","sc-source-address"))if(content.metadata.containsKey(key))meta.append("<meta:user-defined meta:name=\"").append(key).append("\" meta:value-type=\"string\">").append(escape(content.metadata.get(key))).append("</meta:user-defined>");
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><office:document-meta "+NS+"><office:meta>"+meta+"</office:meta></office:document-meta>";
    }
    private static String text(String value) {
        return escape(value).replace("\t","<text:tab/>").replace("\n","<text:line-break/>").replace(" ","<text:s/>");
    }
    private static String escape(String value) {
        return value.replaceAll("[\\x00-\\x08\\x0b\\x0c\\x0e-\\x1f]","").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");
    }
    private static byte[] bytes(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static String number(double value){return String.format(Locale.ROOT,"%.4f",value);}
}
