package com.turkerozturk.pdf;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OfficeDocumentExportTest {
    private PdfExportOptions options(boolean pages,boolean metadata) {
        return new PdfExportOptions("Letter","landscape",true,true,true,true,true,metadata,true,true,true,pages);
    }
    private String image()throws Exception {
        var out=new ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(3,2,java.awt.image.BufferedImage.TYPE_INT_RGB),"png",out);
        return "data:image/png;base64,"+Base64.getEncoder().encodeToString(out.toByteArray());
    }
    private org.w3c.dom.Document prepare(PdfExportOptions options)throws Exception {
        return new NodePdfDocument().prepare("Türkçe {{fa-solid fa-image}}", "<div>  first\n\nlast\tcell</div>"
                +"<p><b>Bold</b> <i>Italic</i> <u>Underlined</u> <s>Strike</s> <span style='color:#123456;background-color:yellow'>Color</span></p>"
                +"<div>prefix<span>first<br/>second</span>suffix</div><pre>code\n  indented</pre>"
                +"<p id='target'>Anchor</p><p><a href='#target'>Local link</a> <a href='https://example.org/a?q=one&amp;two=2'>Web link</a></p>"
                +"<table><tr><th rowspan='2'>Header</th><td colspan='2'>Merged</td></tr><tr><td>Left</td><td>Right</td></tr></table>"
                +"<p><img src='"+image()+"'/></p><div>{{ctb:ct_camera}} {{fa-solid fa-image}}</div>"
                +"<script>BAD_SCRIPT</script><img src='http://127.0.0.1/secret'/><a href='file:///etc/passwd'>Bad link</a>",
                1,options,new PdfSourceMetadata.Source("Source","jdbc:sqlite:demo.ctb"));
    }
    @Test void docxIsEditableWithNativeTablesFormattingLinksFieldsAndEmbeddedSymbols()throws Exception {
        var options=options(false,true);byte[] bytes=OfficeDocumentRenderer.render(prepare(options),options,OfficeFormat.DOCX);
        try(var doc=new XWPFDocument(new ByteArrayInputStream(bytes));var extract=new XWPFWordExtractor(doc)) {
            assertThat(extract.getText()).contains("Türkçe","first\n\nlast","prefixfirst\nsecondsuffix","Merged","Left","Right","code\n  indented").doesNotContain("BAD_SCRIPT","{{");
            var errors=new ArrayList<org.apache.xmlbeans.XmlError>();
            assertThat(doc.getDocument().validate(new org.apache.xmlbeans.XmlOptions().setErrorListener(errors))).as(errors.toString()).isTrue();
            assertThat(doc.getTables()).hasSize(1);assertThat(doc.getAllPictures().size()).isGreaterThanOrEqualTo(3);
            assertThat(doc.getDocument().getBody().getSectPr().getPgSz().getW().toString()).isEqualTo("15840");
            assertThat(doc.getDocument().getBody().getSectPr().getPgSz().getH().toString()).isEqualTo("12240");
            assertThat(doc.getProperties().getCoreProperties().getCreator()).isEqualTo("SweetCherry");
        }
        var zip=unzip(bytes);String xml=utf(zip,"word/document.xml");
        assertThat(xml).contains("w:gridSpan","w:vMerge","w:anchor=\"scb0\"","123456","FFFF00".toLowerCase(Locale.ROOT));
        assertThat(utf(zip,"word/_rels/document.xml.rels")).contains("https://example.org/a?q=one&amp;two=2").doesNotContain("127.0.0.1","file:");
        assertThat(utf(zip,"word/footer1.xml")).contains("PAGE","NUMPAGES");
        assertThat(utf(zip,"word/header1.xml")).contains(".docx").doesNotContain(".pdf");
    }
    @Test void odtPackageIsSelfContainedAndPreservesWhitespaceTablesStylesAndNavigation()throws Exception {
        var options=options(false,true);byte[] bytes=OfficeDocumentRenderer.render(prepare(options),options,OfficeFormat.ODT);
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))) {
            var first=zip.getNextEntry();assertThat(first.getName()).isEqualTo("mimetype");assertThat(first.getMethod()).isEqualTo(ZipEntry.STORED);
            assertThat(new String(zip.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).isEqualTo(OfficeFormat.ODT.mediaType());
        }
        var files=unzip(bytes);for(var name:List.of("content.xml","styles.xml","meta.xml","META-INF/manifest.xml"))xml(files.get(name));
        String content=utf(files,"content.xml");
        assertThat(content).contains("text:line-break","text:tab","text:s/>","table:table-cell","table:number-columns-spanned=\"2\"","table:number-rows-spanned=\"2\"","table:covered-table-cell","text:bookmark","xlink:href=\"#scb0\"","#123456","#ffff00").doesNotContain("BAD_SCRIPT","127.0.0.1","file:","{{");
        assertThat(files.keySet().stream().filter(name->name.startsWith("Pictures/")).count()).isGreaterThanOrEqualTo(3);
        assertThat(utf(files,"styles.xml")).contains("27.9400cm","21.5900cm","text:page-number","text:page-count",".odt");
        assertThat(utf(files,"meta.xml")).contains("SweetCherry","jdbc:sqlite:demo.ctb");
        // Every embedded-image link resolves to a local ZIP member, also declared in the manifest.
        var doc=xml(files.get("content.xml"));var images=doc.getElementsByTagNameNS("urn:oasis:names:tc:opendocument:xmlns:drawing:1.0","image");
        for(int i=0;i<images.getLength();i++) {
            String path=((org.w3c.dom.Element)images.item(i)).getAttributeNS("http://www.w3.org/1999/xlink","href");
            assertThat(files).containsKey(path);assertThat(utf(files,"META-INF/manifest.xml")).contains(path);
        }
    }
    @Test void subtreePreservesOccurrenceOrderHeadingDepthContentsAndOptionalPageBreaks()throws Exception {
        for(var format:OfficeFormat.values())for(boolean newPage:new boolean[]{false,true}) {
            var options=options(newPage,false);
            var document=new SubtreePdfDocument().prepare(List.of(
                    new SubtreePdfDocument.Part(1,1,0,"Root","<div>Root content</div>"),
                    new SubtreePdfDocument.Part(70,2,1,"Shared","<div>Shared content</div>")),options,null,true,"İçindekiler");
            var files=unzip(OfficeDocumentRenderer.render(document,options,format));
            String xml=utf(files,format==OfficeFormat.DOCX?"word/document.xml":"content.xml");
            String visible=xml.replace("<text:s/>"," ");
            assertThat(visible).contains("İçindekiler","Root content","Shared content","scb0","scb1");
            if(format==OfficeFormat.DOCX) {
                assertThat(xml).contains("Heading1","Heading2");
                assertThat(count(xml,"w:pageBreakBefore")).isEqualTo(newPage?2:1);
            } else {
                assertThat(xml).contains("text:outline-level=\"1\"","text:outline-level=\"2\"");
                assertThat(count(xml,"fo:break-before=\"page\"")).isGreaterThan(0);
            }
            String metadata=utf(files,format==OfficeFormat.DOCX?"docProps/core.xml":"meta.xml");
            assertThat(metadata).doesNotContain("jdbc:sqlite","SweetCherry");
        }
    }
    @Test void officeUsesTheSameTraversalSharedContentResolutionAndLimitsAsPdf()throws Exception {
        var children=mock(com.turkerozturk.children.ChildrenService.class);var nodes=mock(com.turkerozturk.node.NodeService.class);
        var root=new com.turkerozturk.children.Children().setNodeId(1L).setFatherId(0L).setSequence(1L);root.setMasterId(2L);
        when(children.findById(1L)).thenReturn(root);when(children.getChildren()).thenReturn(List.of(root));
        var node=mock(com.turkerozturk.node.Node.class);when(node.getName()).thenReturn("Shared");when(node.getTxt()).thenReturn("Stored content");when(nodes.findById(2L)).thenReturn(node);
        var pdf=mock(NodePdfRenderer.class);var service=new NodePdfExportService(children,nodes,mock(com.turkerozturk.richtext.experimental.RichTextRenderingService.class),pdf);
        for(var format:OfficeFormat.values()) {
            var result=service.exportOfficeSubtree(1,PdfExportOptions.defaults(),null,false,"Contents",com.turkerozturk.richtext.experimental.PdfObjectSelection.all(),format);
            assertThat(result.title()).isEqualTo("Shared");assertThat(result.bytes()).isNotEmpty();
        }
        verifyNoInteractions(pdf);
        var limits=new PdfExportLimits();limits.setMaxNodeTextCharacters(2);service.configureLimits(limits);
        assertThatThrownBy(()->service.exportOffice(1,PdfExportOptions.defaults(),null,com.turkerozturk.richtext.experimental.PdfObjectSelection.all(),OfficeFormat.DOCX))
                .isInstanceOfSatisfying(org.springframework.web.server.ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(413));
        assertThat(OfficeFormat.ODT.filename("name {{fa-solid fa-image}} / :",1)).doesNotContain("{{","/",":").endsWith(".odt");
        assertThatThrownBy(()->OfficeFormat.parse("../../html")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
    @Test void malformedOverlappingTableSpansTerminateAndExcessiveColumnsAreRejected() {
        for(var format:OfficeFormat.values()) {
            org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(java.time.Duration.ofSeconds(5),()-> {
                var options=PdfExportOptions.defaults();
                var overlap=new NodePdfDocument().prepare("Table","<table><tr><td>A</td><td rowspan='2'>B</td></tr><tr><td colspan='2'>Overlap</td></tr></table>",1);
                assertThat(OfficeDocumentRenderer.render(overlap,options,format)).isNotEmpty();
            });
            var wide=new NodePdfDocument().prepare("Wide","<table><tr><td colspan='1000'>A</td><td>B</td></tr></table>",1);
            assertThatThrownBy(()->OfficeDocumentRenderer.render(wide,PdfExportOptions.defaults(),format))
                .isInstanceOfSatisfying(org.springframework.web.server.ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(413));
        }
    }
    static Map<String,byte[]> unzip(byte[] data)throws IOException {
        var result=new LinkedHashMap<String,byte[]>();try(var zip=new ZipInputStream(new ByteArrayInputStream(data))) {
            ZipEntry entry;while((entry=zip.getNextEntry())!=null)result.put(entry.getName(),zip.readAllBytes());
        }return result;
    }
    static String utf(Map<String,byte[]> files,String name){return new String(files.get(name),java.nio.charset.StandardCharsets.UTF_8);}
    static org.w3c.dom.Document xml(byte[] bytes)throws Exception {
        var factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
    }
    private long count(String text,String value){return (text.length()-text.replace(value,"").length())/value.length();}
}
