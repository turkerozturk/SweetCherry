package com.turkerozturk.richtext.editing;

import com.turkerozturk.login.*;
import com.turkerozturk.multipledatabases.*;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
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

class WebBookmarkSecurityTest {
 @AfterEach void clear(){TenantContext.clear();}
 @Test void readersMayPreviewButAnonymousStaleMissingAndDisabledRequestsCannotFetch()throws Exception{
  try(var context=new AnnotationConfigWebApplicationContext()){
   context.setServletContext(new MockServletContext());context.register(Config.class);context.refresh();
   var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();var session=new MockHttpSession();session.setAttribute(TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN,"current");TenantContext.setCurrentTenant("Read-only source");String url="/nodes/web-bookmarks/55";
   var service=context.getBean(WebBookmarkService.class);when(service.load(55)).thenReturn(new WebBookmarkService.Preview("<p>Safe</p>"));
   mvc.perform(get(url).session(session).param("_tenantView","old").with(user("reader").roles("USER"))).andExpect(status().isConflict());
   mvc.perform(get(url).session(session).with(user("reader").roles("USER"))).andExpect(status().isBadRequest());
   mvc.perform(get(url).session(session).param("_tenantView","current").with(anonymous())).andExpect(status().is3xxRedirection());verifyNoInteractions(service);
   mvc.perform(get(url).session(session).param("_tenantView","current").param("url","http://127.0.0.1/").with(user("reader").roles("USER"))).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"));verify(service).load(55);clearInvocations(service);
   mvc.perform(post(url).session(session).param("_tenantView","current").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isMethodNotAllowed());
   var snapshots=context.getBean(WebBookmarkSnapshotService.class);when(snapshots.source(55)).thenReturn(new WebBookmarkSnapshotService.Source("https://example.org","revision"));
   mvc.perform(post(url+"/refresh").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isForbidden());
   mvc.perform(post(url+"/refresh").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN"))).andExpect(result->org.assertj.core.api.Assertions.assertThat(result.getResponse().getStatus()).isIn(302,403));
   mvc.perform(post(url+"/refresh").session(session).param("_tenantView","old").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isConflict());
   mvc.perform(post(url+"/refresh").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","false").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isBadRequest());
   verifyNoInteractions(snapshots);
   when(service.download("https://example.org")).thenReturn(new WebContentImportService.Result("Title","https://example.org","<p>Content</p>",java.util.Map.of(),0));
   mvc.perform(post(url+"/refresh").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isOk());verify(snapshots).save(eq(55L),eq("revision"),any());clearInvocations(service);
   clearInvocations(service,snapshots);
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isForbidden());
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","old").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isConflict());
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","false").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isBadRequest());
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
   verifyNoInteractions(service,snapshots);
   when(snapshots.duplicateSnapshot(55,"revision",null)).thenReturn(123L);
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").param("url","http://169.254.169.254/").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.nodeId").value("123"));
   verify(snapshots).duplicateSnapshot(55,"revision",null);verifyNoInteractions(service);clearInvocations(snapshots);
   when(snapshots.source(55)).thenReturn(new WebBookmarkSnapshotService.Source("https://example.org","revision",true));
   when(service.download("https://example.org")).thenThrow(new PublicWebFetcher.Problem("blocked"));
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isUnprocessableEntity());
   verify(snapshots,never()).duplicateSnapshot(anyLong(),anyString(),any());clearInvocations(service,snapshots);
   var fresh=new WebContentImportService.Result("","https://example.org","<p>Fresh</p>",java.util.Map.of(),0);
   doReturn(fresh).when(service).download("https://example.org");when(snapshots.duplicateSnapshot(55,"revision",fresh)).thenReturn(124L);
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.nodeId").value("124"));
   verify(snapshots).duplicateSnapshot(55,"revision",fresh);clearInvocations(service,snapshots);
   doAnswer(call->{session.setAttribute(TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN,"changed");return new WebContentImportService.Result("","https://example.org","<p>Fetched</p>",java.util.Map.of(),0);}).when(service).download("https://example.org");
   mvc.perform(post(url+"/snapshot").session(session).param("_tenantView","current").param("revision","revision").param("confirmed","true").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isConflict());
   verify(snapshots,never()).duplicateSnapshot(anyLong(),anyString(),any());session.setAttribute(TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN,"current");clearInvocations(service);
   var configuration=context.getBean(com.turkerozturk.settings.editing.ApplicationSettingsService.class);
   when(configuration.read()).thenReturn(new com.turkerozturk.settings.editing.ApplicationSettingsService.Snapshot("application.yml","config-revision",java.util.Map.of(WebFetchPreferences.AGENT,""),java.util.Map.of()));
   mvc.perform(post("/settings/web-fetch").param("revision","config-revision").param("userAgent","Custom").with(user("reader").roles("USER")).with(csrf())).andExpect(status().isForbidden());
   verify(configuration,never()).save(any(),any());
   mvc.perform(post("/settings/web-fetch").param("revision","config-revision").param("userAgent","Custom").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().is3xxRedirection());
   verify(configuration).save(eq("config-revision"),eq(java.util.Map.of(WebFetchPreferences.AGENT,"Custom")));
   ReflectionTestUtils.setField(context.getBean(WebBookmarkController.class),"enabled",false);
   mvc.perform(get(url).session(session).param("_tenantView","current").with(user("reader").roles("USER"))).andExpect(status().isNotFound());verifyNoInteractions(service);
   ReflectionTestUtils.setField(context.getBean(WebBookmarkController.class),"enabled",true);when(service.load(55)).thenThrow(new PublicWebFetcher.Problem("blocked"));
   mvc.perform(get(url).session(session).param("_tenantView","current").with(user("reader").roles("USER"))).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("blocked"));
  }
 }
 @Configuration @EnableWebSecurity @EnableWebMvc @org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity static class Config implements WebMvcConfigurer{
  @Bean jakarta.persistence.EntityManagerFactory entityManagerFactory(){return mock(jakarta.persistence.EntityManagerFactory.class);}
  @Bean InMemoryUserDetailsManager users(){return new InMemoryUserDetailsManager();}
  @Bean com.turkerozturk.settings.editing.ApplicationSettingsService configuration(){return mock(com.turkerozturk.settings.editing.ApplicationSettingsService.class);}
  @Bean WebFetchPreferences preferences(){return new WebFetchPreferences(new org.springframework.mock.env.MockEnvironment());}
  @Bean WebFetchSettingsController fetchSettings(WebFetchPreferences preferences,com.turkerozturk.settings.editing.ApplicationSettingsService settings){return new WebFetchSettingsController(preferences,settings);}
  @Bean WebBookmarkSnapshotService snapshots(){return mock(WebBookmarkSnapshotService.class);}
  @Bean WebBookmarkService service(){return mock(WebBookmarkService.class);}
  @Bean WebBookmarkController controller(WebBookmarkService service){return new WebBookmarkController(service);}
  @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(new TenantRequiredInterceptor());}
  @Bean SecurityFilterChain chain(HttpSecurity http)throws Exception{var config=new SecurityConfig();ReflectionTestUtils.setField(config,"loginUserName","user");ReflectionTestUtils.setField(config,"loginAdminName","admin");return config.filterChain(http,new LoginAttemptLimiter(),new LoginClientAddressResolver(""));}
 }
}
