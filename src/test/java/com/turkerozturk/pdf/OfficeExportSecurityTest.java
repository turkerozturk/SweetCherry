package com.turkerozturk.pdf;
import com.turkerozturk.login.*;
import com.turkerozturk.multipledatabases.*;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;
class OfficeExportSecurityTest {
 @AfterEach void clear(){TenantContext.clear();}
 @Test void readerExportsRequireLoginCsrfAndCurrentTenantAndValidateFormatBeforeExport()throws Exception {
  try(var context=new AnnotationConfigWebApplicationContext()) {
   context.setServletContext(new MockServletContext());context.register(Config.class);context.refresh();
   var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
   var session=new MockHttpSession();session.setAttribute(TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN,"current");TenantContext.setCurrentTenant("Notes");
   var service=context.getBean(NodePdfExportService.class);clearInvocations(service);
   when(service.title(1)).thenReturn("Node");
   when(service.exportOffice(eq(1L),any(),isNull(),any(),any())).thenReturn(new NodePdfExportService.Export("Name {{fa-solid fa-image}}",new byte[]{1,2}));
   mvc.perform(post("/nodes/document/1").session(session).param("_tenantView","current").param("format","docx").with(csrf())).andExpect(status().is3xxRedirection());
   mvc.perform(post("/nodes/document/1").session(session).param("_tenantView","current").param("format","docx").with(user("reader").roles("USER")).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
   for(String token:java.util.List.of("old",""))mvc.perform(post("/nodes/document/1").session(session).param("_tenantView",token).param("format","docx").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isConflict());
   mvc.perform(post("/nodes/document/1").session(session).param("_tenantView","current").param("format","html").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isBadRequest());
   mvc.perform(post("/nodes/document/1").session(session).param("format","docx").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isConflict());
   verifyNoInteractions(service);
   for(var format:OfficeFormat.values()) {
    mvc.perform(get("/nodes/document/1").session(session).param("_tenantView","current").param("format",format.extension()).with(user("reader").roles("USER"))).andExpect(status().isOk()).andExpect(view().name("node/pdfExportOptions")).andExpect(model().attribute("officeFormat",format.extension()));
    mvc.perform(post("/nodes/document/1").session(session).param("_tenantView","current").param("format",format.extension()).param("colors","true").with(user("reader").roles("USER")).with(csrf()))
     .andExpect(status().isOk()).andExpect(header().string("Content-Type",format.mediaType())).andExpect(header().string("Cache-Control","no-store"));
   }
   assertThat(NodePdfOptionsController.remembered(session).colors()).isTrue();
   when(service.exportOfficeSubtree(eq(1L),any(),isNull(),eq(true),eq("İçindekiler"),any(),eq(OfficeFormat.ODT))).thenReturn(new NodePdfExportService.Export("Branch",new byte[]{3}));
   mvc.perform(get("/nodes/document/1/subtree").session(session).param("_tenantView","current").param("format","odt").with(user("reader").roles("USER")))
    .andExpect(status().isOk()).andExpect(model().attribute("includeDescendants",true));
   mvc.perform(post("/nodes/document/1/subtree").session(session).param("_tenantView","current").param("format","odt").param("contents","true").param("inlineLinks","true").param("newPagePerNode","true").param("images","true").locale(java.util.Locale.forLanguageTag("tr")).with(user("reader").roles("USER")).with(csrf()))
    .andExpect(status().isOk()).andExpect(header().string("Content-Type",OfficeFormat.ODT.mediaType()));
   verify(service).exportOfficeSubtree(eq(1L),argThat(options->options.inlineLinks()&&options.newPagePerNode()),isNull(),eq(true),eq("İçindekiler"),argThat(objects->objects.images()&&!objects.tables()),eq(OfficeFormat.ODT));
   assertThat(session.getAttribute("NODE_PDF_CONTENTS")).isEqualTo(true);
   var saved=NodePdfOptionsController.remembered(session);
   when(service.exportOffice(eq(1L),any(),isNull(),any(),any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE));
   mvc.perform(post("/nodes/document/1").session(session).param("_tenantView","current").param("format","odt").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isPayloadTooLarge());
   assertThat(NodePdfOptionsController.remembered(session)).isEqualTo(saved);
   clearInvocations(service);TenantContext.clear();
   mvc.perform(post("/nodes/document/1").session(session).param("_tenantView","current").param("format","docx").with(user("reader").roles("USER")).with(csrf())).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/"));verifyNoInteractions(service);
  }
 }
 @Configuration @EnableWebSecurity @EnableWebMvc @EnableMethodSecurity static class Config implements WebMvcConfigurer{
  @Bean jakarta.persistence.EntityManagerFactory entityManagerFactory(){return mock(jakarta.persistence.EntityManagerFactory.class);}
  @Bean InMemoryUserDetailsManager users(){return new InMemoryUserDetailsManager();}
  @Bean PdfExportLimits limits(){return new PdfExportLimits();}
  @Bean com.turkerozturk.node.fragments.NodeFragmentService fragments(){return mock(com.turkerozturk.node.fragments.NodeFragmentService.class);}
  @Bean com.turkerozturk.node.fragments.NodeFragmentSettings fragmentSettings(){return mock(com.turkerozturk.node.fragments.NodeFragmentSettings.class);}
  @Bean NodePdfExportService service(){return mock(NodePdfExportService.class);}
  @Bean NodeOfficeExportController controller(NodePdfExportService service){var messages=new org.springframework.context.support.StaticMessageSource();messages.addMessage("pdf.options.contents",java.util.Locale.forLanguageTag("tr"),"İçindekiler");return new NodeOfficeExportController(service,mock(PdfSourceMetadata.class),messages);}
  @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(new TenantRequiredInterceptor());}
  @Bean SecurityFilterChain chain(HttpSecurity http)throws Exception{var config=new SecurityConfig();ReflectionTestUtils.setField(config,"loginUserName","user");ReflectionTestUtils.setField(config,"loginAdminName","admin");return config.filterChain(http,new LoginAttemptLimiter(),new LoginClientAddressResolver(""));}
 }
}
