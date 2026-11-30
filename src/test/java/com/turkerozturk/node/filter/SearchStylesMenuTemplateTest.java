package com.turkerozturk.node.filter;

import java.util.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.StaticWebApplicationContext;
import org.springframework.web.servlet.support.RequestContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.context.webmvc.SpringWebMvcThymeleafRequestContext;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import static org.assertj.core.api.Assertions.*;

class SearchStylesMenuTemplateTest {
 @Test void titleStyleControlsAndMenuGroupsRenderInBothLanguages()throws Exception{
  for(String language:List.of("en","tr")){
   var servlet=new MockServletContext();var request=new MockHttpServletRequest(servlet);var response=new MockHttpServletResponse();
   request.setContextPath("/app");request.setRequestURI("/app/nodesadvancedwithbinding");var locale=Locale.forLanguageTag(language);request.addPreferredLocale(locale);
   try(var app=new StaticWebApplicationContext()){
    app.setServletContext(servlet);app.refresh();servlet.setAttribute(WebApplicationContext.ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE,app);
    var messages=new Properties();try(var in=getClass().getResourceAsStream("/messages_"+language+".properties")){messages.load(new java.io.InputStreamReader(in,StandardCharsets.UTF_8));}
    messages.stringPropertyNames().forEach(key->app.getStaticMessageSource().addMessage(key,locale,messages.getProperty(key)));
    var form=new FormSearch();form.setBoldFilter(true);form.setItalicFilter(false);form.setStrikethroughFilter(true);
    Map<String,Object> model=new HashMap<>();model.put("formSearch",form);model.put("nodes",org.springframework.data.domain.Page.empty());model.put("searchTags",List.of());model.put("searchSyntaxes",List.of());model.put("currentTenantName","Demo");model.put("tenantViewToken","token");
    model.put("thymeleafRequestContext",new SpringWebMvcThymeleafRequestContext(new RequestContext(request,response,servlet,model),request));
    var engine=new SpringTemplateEngine();var resolver=new org.thymeleaf.templateresolver.ClassLoaderTemplateResolver();resolver.setPrefix("templates/");resolver.setSuffix(".html");resolver.setCharacterEncoding("UTF-8");engine.setTemplateResolver(resolver);engine.setMessageSource(app);
    var web=new WebContext(JakartaServletWebApplication.buildApplication(servlet).buildExchange(request,response),locale,model);
    var html=engine.process("node/advancedSearch",web);var doc=org.jsoup.Jsoup.parse(html);assertThat(html).doesNotContain("??");
    for(String flag:List.of("boldFilter","italicFilter","underlineFilter","strikethroughFilter"))assertThat(doc.select("select[name="+flag+"] option").eachAttr("value")).containsExactly("","true","false");
    assertThat(doc.selectFirst("#boldFilter option[selected]").val()).isEqualTo("true");assertThat(doc.selectFirst("#italicFilter option[selected]").val()).isEqualTo("false");assertThat(doc.selectFirst("#underlineFilter option").val()).isEmpty();assertThat(doc.select("#underlineFilter option[selected]").eachAttr("value")).allMatch(String::isEmpty);
    html=engine.process("common/viewModeFragment",web);doc=org.jsoup.Jsoup.parse(html);assertThat(html).doesNotContain("??","SweetCherry Special 1");
    var tabulator=doc.selectFirst("a[href='/app/cherrytemplatetasks']");assertThat(tabulator.text()).isEqualTo(language.equals("tr")?"Tabulator (zor)":"Tabulator (difficult)");
    assertThat(tabulator.closest("details").select("a").last()).isEqualTo(tabulator);
    var shared=doc.selectFirst("a[href^='/app/nodes/shared']");assertThat(shared.parent().previousElementSibling().selectFirst("a").attr("href")).contains("/nodes/timeline/created");
    var urls=doc.selectFirst("a[href^='/app/nodes/url-contents']");assertThat(urls.text()).isEqualTo(language.equals("tr")?"URL İçerikleri":"URL Contents");
    assertThat(urls.closest("details").select("a").last()).isEqualTo(urls);assertThat(urls.attr("href")).contains("_tenantView=token");
    model.put("timelineTitleKey","timeline.urlContents");model.put("timelineUrlContents",true);model.put("timelinePath","/nodes/url-contents");model.put("timelineSort","modified");model.put("timelineDirection","desc");model.put("timelineLimit",50);model.put("nodes",List.of());
    var listWeb=new WebContext(JakartaServletWebApplication.buildApplication(servlet).buildExchange(request,response),locale,model);
    var page=engine.process("node/timeline",listWeb);assertThat(page).doesNotContain("??");assertThat(org.jsoup.Jsoup.parse(page).selectFirst("h1").text()).isEqualTo(urls.text());
    var gallery=doc.selectFirst("a[href^='/app/image-gallery']").closest("details");assertThat(gallery.selectFirst("summary").text()).isEqualTo(language.equals("tr")?"Galeriler":"Galleries");
    assertThat(gallery.select("a").eachAttr("href")).hasSize(3).allMatch(url->url.contains("_tenantView=token"));
   }
  }
 }
}
