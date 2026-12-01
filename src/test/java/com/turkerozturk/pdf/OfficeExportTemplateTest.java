package com.turkerozturk.pdf;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mock.web.*;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import static org.assertj.core.api.Assertions.*;

class OfficeExportTemplateTest {
    @Test void bothLanguagesRenderSameWizardForSingleAndSubtreeAndLeavePdfRoutesIntact() {
        for(var locale:List.of(Locale.ENGLISH,Locale.forLanguageTag("tr")))for(boolean subtree:new boolean[]{false,true}) {
            var engine=new SpringTemplateEngine();var resolver=new ClassLoaderTemplateResolver();
            resolver.setPrefix("templates/");resolver.setSuffix(".html");resolver.setCharacterEncoding("UTF-8");engine.setTemplateResolver(resolver);
            var messages=new ResourceBundleMessageSource();messages.setBasename("messages");messages.setDefaultEncoding("UTF-8");engine.setTemplateEngineMessageSource(messages);
            var servlet=new MockServletContext();var context=new WebContext(JakartaServletWebApplication.buildApplication(servlet).buildExchange(new MockHttpServletRequest(servlet),new MockHttpServletResponse()),locale);
            context.setVariable("nodeId",7L);context.setVariable("nodeName","Title");context.setVariable("tenantViewToken","current");context.setVariable("includeDescendants",subtree);context.setVariable("contents",true);
            context.setVariable("objects",com.turkerozturk.richtext.experimental.PdfObjectSelection.all());context.setVariable("options",PdfExportOptions.defaults());
            for(boolean office:new boolean[]{false,true}) {
                context.setVariable("officeExport",office);context.setVariable("officeFormat","odt");
                String html=engine.process("node/pdfExportOptions",context);assertThat(html).doesNotContain("??");
                var doc=org.jsoup.Jsoup.parse(html);
                assertThat(doc.selectFirst("form").attr("action")).isEqualTo("/nodes/"+(office?"document":"pdf")+"/7"+(subtree?"/subtree":""));
                assertThat(doc.select("select[name=format]").size()).isEqualTo(office?1:0);
                if(office)assertThat(doc.selectFirst("select[name=format] option[selected]").val()).isEqualTo("odt");
                assertThat(doc.selectFirst("input[name=_tenantView]").val()).isEqualTo("current");
                assertThat(doc.selectFirst("select[name=newPagePerNode] option[selected]").val()).isEqualTo("false");
            }
        }
    }
}
