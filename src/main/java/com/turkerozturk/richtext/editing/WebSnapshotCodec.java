package com.turkerozturk.richtext.editing;

import com.turkerozturk.richtext.experimental.*;
import java.util.*;
import org.jsoup.nodes.*;

/** Converts inert imported HTML into native CTB text, image and table rows. */
final class WebSnapshotCodec {
    record Image(int offset,byte[] png){}
    record Table(int offset,String xml){}
    record Snapshot(String xml,List<Image> images,List<Table> tables){}
    private final List<RichTextDocument.TextRun> runs=new ArrayList<>();
    private final List<Image> images=new ArrayList<>();
    private final List<Table> tables=new ArrayList<>();
    private final Map<String,byte[]> png=new HashMap<>();
    private int cursor,textCursor;
    static Snapshot convert(WebContentImportService.Result result){
        var codec=new WebSnapshotCodec();result.images().forEach((key,data)->codec.png.put(key,RasterImageNormalizer.dataUrl(data,10_000_000).bytes()));
        var body=org.jsoup.Jsoup.parseBodyFragment(result.html()).body();
        for(var node:body.childNodes())codec.walk(node,Map.of(),0);
        return new Snapshot(new RichTextXmlWriter().write(new RichTextDocument(codec.runs)),List.copyOf(codec.images),List.copyOf(codec.tables));
    }
    private void text(String value,Map<String,String> attributes){
        if(value.isEmpty())return;int count=value.codePointCount(0,value.length());
        runs.add(new RichTextDocument.TextRun(value,attributes,textCursor));textCursor+=count;cursor+=count;
    }
    private void walk(org.jsoup.nodes.Node node,Map<String,String> attributes,int depth){
        if(depth>128)throw new IllegalArgumentException("HTML nesting too deep");
        if(node instanceof TextNode text){text(text.getWholeText(),attributes);return;}
        if(!(node instanceof Element element))return;
        String tag=element.normalName();var style=new HashMap<>(attributes);
        switch(tag){case "script","style","iframe","object","embed"->{return;}
            case "b","strong"->style.put("weight","heavy");case "i","em"->style.put("style","italic");
            case "u"->style.put("underline","single");case "s","strike","del"->style.put("strikethrough","true");
            case "a"->{try{var uri=java.net.URI.create(element.attr("href"));if(Set.of("http","https").contains(uri.getScheme())&&uri.getHost()!=null&&uri.getRawUserInfo()==null)style.put("link","webs "+uri);}catch(IllegalArgumentException ignored){}}
            case "pre","code"->style.put("family","monospace");
            case "h1","h2","h3","h4","h5","h6"->style.put("scale",tag);
            case "br"->{text("\n",style);return;}
            case "img"->{var data=png.get(element.attr("data-import-image"));if(data!=null)images.add(new Image(cursor++,data));else text(element.attr("alt"),style);return;}
            case "table"->{
                var rows=new ArrayList<List<String>>();int columns=0;
                for(var row:element.select("tr")){if(row.closest("table")!=element)continue;var cells=new ArrayList<String>();
                    for(var cell:row.children())if(Set.of("td","th").contains(cell.normalName()))cells.add(cell.text());
                    if(!cells.isEmpty()){rows.add(cells);columns=Math.max(columns,cells.size());}}
                if(!rows.isEmpty()){
                    for(var row:rows)while(row.size()<columns)row.add("");
                    for(int start=0;start<rows.size();start+=100)for(int column=0;column<columns;column+=20){
                        var slice=new ArrayList<List<String>>();for(int r=start;r<Math.min(start+100,rows.size());r++)slice.add(rows.get(r).subList(column,Math.min(column+20,columns)));
                        tables.add(new Table(cursor++,RichTextTableCodec.write(slice,null)));
                    }
                }
                for(var image:element.select("img"))walk(image,attributes,depth+1);
                return;
            }
            default->{}
        }
        for(var child:element.childNodes())walk(child,style,depth+1);
        if(element.isBlock())text("\n",attributes);
    }
}
