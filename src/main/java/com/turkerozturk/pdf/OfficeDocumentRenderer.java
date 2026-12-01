package com.turkerozturk.pdf;

import java.io.*;
import java.math.BigInteger;
import java.util.*;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.poi.wp.usermodel.HeaderFooterType;
import org.apache.poi.util.Units;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.*;

/** Native editable files, with no HTML altChunk, shell converter or external resource reader. */
final class OfficeDocumentRenderer {
    private OfficeDocumentRenderer() {}
    static byte[] render(org.w3c.dom.Document document,PdfExportOptions options,OfficeFormat format) {
        var content=OfficeContent.from(document);
        try {return format==OfficeFormat.DOCX?docx(content,options):new OdtDocumentWriter(content,options).write();}
        catch(IOException error){throw new IllegalStateException("Office document export failed",error);}
    }
    private static byte[] docx(OfficeContent content,PdfExportOptions options)throws IOException {
        try(var document=new XWPFDocument();var output=new ByteArrayOutputStream()) {
            var section=document.getDocument().getBody().addNewSectPr();
            var size=section.addNewPgSz();long width=options.paper().equals("A4")?11906:12240,height=options.paper().equals("A4")?16838:15840;
            size.setW(BigInteger.valueOf(options.orientation().equals("landscape")?height:width));
            size.setH(BigInteger.valueOf(options.orientation().equals("landscape")?width:height));
            size.setOrient(options.orientation().equals("landscape")?STPageOrientation.LANDSCAPE:STPageOrientation.PORTRAIT);
            var margins=section.addNewPgMar();margins.setTop(BigInteger.valueOf(1020));margins.setBottom(BigInteger.valueOf(1020));
            margins.setLeft(BigInteger.valueOf(1020));margins.setRight(BigInteger.valueOf(1020));
            margins.setHeader(BigInteger.valueOf(360));margins.setFooter(BigInteger.valueOf(360));margins.setGutter(BigInteger.ZERO);
            var styles=document.createStyles();
            for(int level=1;level<=9;level++) {
                var style=CTStyle.Factory.newInstance();style.setStyleId("Heading"+level);style.setType(STStyleType.PARAGRAPH);
                style.addNewName().setVal("heading "+level);style.addNewPPr().addNewOutlineLvl().setVal(BigInteger.valueOf(level-1));
                styles.addStyle(new XWPFStyle(style));
            }
            if(options.filenameHeader()) document.createHeader(HeaderFooterType.DEFAULT).createParagraph().createRun()
                    .setText(content.filename.replaceFirst("\\.pdf$",".docx"));
            if(options.pageNumbers()) {
                var footer=document.createFooter(HeaderFooterType.DEFAULT).createParagraph();footer.setAlignment(ParagraphAlignment.CENTER);
                footer.getCTP().addNewFldSimple().setInstr("PAGE");footer.createRun().setText(" / ");footer.getCTP().addNewFldSimple().setInstr("NUMPAGES");
            }
            if(options.metadata()) {
                var properties=document.getProperties();properties.getCoreProperties().setTitle(content.title);
                properties.getCoreProperties().setCreator("SweetCherry");
                if(content.metadata.containsKey("sc-source-name")) properties.getCustomProperties().addProperty("SweetCherrySource",content.metadata.get("sc-source-name"));
                if(content.metadata.containsKey("sc-source-address")) properties.getCustomProperties().addProperty("SweetCherryConnection",content.metadata.get("sc-source-address"));
            }
            var writer=new DocxWriter(document,options);
            writer.blocks(content.blocks,null);
            document.write(output);return output.toByteArray();
        }
    }
    private static final class DocxWriter {
        private final XWPFDocument document;
        private final PdfExportOptions options;
        private int bookmark;
        private int tableCells;
        DocxWriter(XWPFDocument document,PdfExportOptions options){this.document=document;this.options=options;}
        void blocks(List<OfficeContent.Block> blocks,XWPFTableCell cell) {
            for(var block:blocks) {
                if(block instanceof OfficeContent.Paragraph line) paragraph(line,cell==null?document.createParagraph():cell.addParagraph());
                else if(block instanceof OfficeContent.Table table) {
                    XWPFTable target=cell==null?document.createTable():new XWPFTable(cell.getCTTc().addNewTbl(),cell);
                    table(table,target);
                }
            }
        }
        private void paragraph(OfficeContent.Paragraph line,XWPFParagraph target) {
            target.setSpacingAfter(0);target.setSpacingBefore(0);
            if(line.pageBreak())target.setPageBreak(true);
            if(line.heading()>0&&options.outline())target.setStyle("Heading"+line.heading());
            target.setAlignment(switch(line.align()){case "center"->ParagraphAlignment.CENTER;case "right"->ParagraphAlignment.RIGHT;case "justify"->ParagraphAlignment.BOTH;default->ParagraphAlignment.LEFT;});
            for(var item:line.runs()) {
                if(item.bookmark()!=null) {
                    BigInteger id=BigInteger.valueOf(bookmark++);var start=target.getCTP().addNewBookmarkStart();
                    start.setName(item.bookmark());start.setId(id);target.getCTP().addNewBookmarkEnd().setId(id);continue;
                }
                XWPFRun run;
                if(item.href()!=null&&item.href().startsWith("#")) {
                    var link=target.getCTP().addNewHyperlink();link.setAnchor(item.href().substring(1));
                    run=new XWPFHyperlinkRun(link,link.addNewR(),target);
                }else run=item.href()==null?target.createRun():target.createHyperlinkRun(item.href());
                var style=item.style();
                run.setFontFamily(style.getOrDefault("font-family","Liberation Sans"));
                run.setFontSize(OfficeContent.size(style.get("font-size"),14.6667)*.75);
                run.setBold(Set.of("bold","700","800","900").contains(style.getOrDefault("font-weight","")));
                run.setItalic(style.getOrDefault("font-style","").equals("italic"));
                String decoration=style.getOrDefault("text-decoration","");
                if(decoration.contains("underline"))run.setUnderline(UnderlinePatterns.SINGLE);
                if(decoration.contains("line-through"))run.setStrikeThrough(true);
                String color=OfficeContent.rgb(style.get("color")),background=OfficeContent.rgb(style.get("background-color"));
                if(color!=null)run.setColor(color);
                if(background!=null) {var properties=run.getCTR().isSetRPr()?run.getCTR().getRPr():run.getCTR().addNewRPr();var shading=properties.addNewShd();shading.setVal(STShd.CLEAR);shading.setFill(background);}
                String vertical=style.getOrDefault("vertical-align","");
                if(Set.of("sup","super").contains(vertical))run.setSubscript(VerticalAlign.SUPERSCRIPT);
                if(Set.of("sub").contains(vertical))run.setSubscript(VerticalAlign.SUBSCRIPT);
                if(item.image()!=null) {
                    try {run.addPicture(new ByteArrayInputStream(item.image()),org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG,
                            "image.png",Units.pixelToEMU((int)item.width()),Units.pixelToEMU((int)item.height()));}
                    catch(Exception error){throw new IllegalStateException("Cannot embed document image",error);}
                }else {
                    String[] lines=item.text().split("\n",-1);
                    for(int i=0;i<lines.length;i++) {
                        if(i>0)run.addBreak();String[] tabs=lines[i].split("\t",-1);
                        for(int n=0;n<tabs.length;n++){if(n>0)run.addTab();run.setText(tabs[n]);}
                    }
                }
            }
        }
        private void table(OfficeContent.Table source,XWPFTable target) {
            target.setWidth("100%");target.removeRow(0);
            // Track vertical spans so following rows retain their original column positions.
            var active=new TreeMap<Integer,Span>();int maximum=1;
            for(var sourceRow:source.rows()) {
                var row=target.createRow();while(row.getTableCells().size()>0)row.removeCell(0);
                int column=0,index=0;
                var next=new TreeMap<Integer,Span>();
                while(index<sourceRow.size()||!active.isEmpty()) {
                if(column>=1000||++tableCells>100_000)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
                // Malformed HTML can overlap a prior rowspan with a new colspan.
                // Discard covered continuations rather than waiting for a column already passed.
                active.headMap(column).clear();
                    var continuation=active.remove(column);
                    if(continuation!=null) {
                        var cell=row.createCell();cell.getCTTc().addNewTcPr().addNewVMerge().setVal(STMerge.CONTINUE);
                        if(continuation.columns()>1)cell.getCTTc().getTcPr().addNewGridSpan().setVal(BigInteger.valueOf(continuation.columns()));
                        if(continuation.remaining()>1)next.put(column,new Span(continuation.columns(),continuation.remaining()-1));
                        tableCells+=continuation.columns()-1;
                        if(tableCells>100_000)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
                        column+=continuation.columns();continue;
                    }
                    if(index>=sourceRow.size()) {if(active.isEmpty())break;row.createCell();column++;continue;}
                    var sourceCell=sourceRow.get(index++);var cell=row.createCell();var properties=cell.getCTTc().addNewTcPr();
                    if(sourceCell.columns()>1)properties.addNewGridSpan().setVal(BigInteger.valueOf(sourceCell.columns()));
                    if(sourceCell.rowSpan()>1) {properties.addNewVMerge().setVal(STMerge.RESTART);next.put(column,new Span(sourceCell.columns(),sourceCell.rowSpan()-1));}
                    blocks(sourceCell.blocks(),cell);cell.removeParagraph(0);
                    if(cell.getParagraphs().isEmpty())cell.addParagraph();column+=sourceCell.columns();tableCells+=sourceCell.columns()-1;
                    if(column>1000||tableCells>100_000)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE);
                }
                maximum=Math.max(maximum,column);active=next;
            }
            var grid=target.getCTTbl().getTblGrid();if(grid==null)grid=target.getCTTbl().addNewTblGrid();
            while(grid.sizeOfGridColArray()>0)grid.removeGridCol(0);
            long width=options.orientation().equals("landscape")?(options.paper().equals("A4")?16838:15840):(options.paper().equals("A4")?11906:12240);
            for(int i=0;i<maximum;i++)grid.addNewGridCol().setW(BigInteger.valueOf(Math.max(1,(width-2040)/maximum)));
        }
        private record Span(int columns,int remaining) {}
    }
}
