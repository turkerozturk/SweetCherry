package com.turkerozturk.pdf;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class PdfTitleStylesTest {
    @Test void stylesAppearInSingleAndSubtreeTitles() {
        long bits=7L<<27;
        var doc=new NodePdfDocument().prepare("Title","<p>Body</p>",1,PdfExportOptions.defaults(),null,"test.pdf",bits);
        assertThat(((org.w3c.dom.Element)doc.getElementsByTagName("h1").item(0)).getAttribute("style"))
                .contains("font-style:italic","text-decoration:underline line-through");
        var subtree=new SubtreePdfDocument().prepare(java.util.List.of(
                new SubtreePdfDocument.Part(1,1,0,"Title","<p>Body</p>",bits)),PdfExportOptions.defaults(),null,false,"Contents");
        assertThat(((org.w3c.dom.Element)subtree.getElementsByTagName("h1").item(0)).getAttribute("style"))
                .contains("font-style:italic","text-decoration:underline line-through");
    }
}
