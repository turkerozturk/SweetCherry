package com.turkerozturk.richtext.editing;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import com.turkerozturk.settings.editing.ApplicationSettingsService;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebFetchSettingsTest {
 @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory;
 @Test void savesRootAlongsideAgentAndAppliesItImmediately()throws Exception{
  var service=mock(ApplicationSettingsService.class);when(service.read()).thenReturn(new ApplicationSettingsService.Snapshot("application.yml","revision",Map.of(WebFetchPreferences.AGENT,"",WebFetchPreferences.FILE_ROOT,""),Map.of()));
  var settings=new WebFetchPreferences(new MockEnvironment());var controller=new WebFetchSettingsController(settings,service);
  controller.save("revision","",directory.toUri().toString(),new RedirectAttributesModelMap());
  verify(service).save("revision",Map.of(WebFetchPreferences.AGENT,"",WebFetchPreferences.FILE_ROOT,directory.toUri().toString()));assertThat(settings.effectiveRoot()).isEqualTo(directory.toRealPath().toString());
 }
 @Test void savePersistsAgentAndAppliesItWithoutRestart()throws Exception{
  var service=mock(ApplicationSettingsService.class);when(service.read()).thenReturn(new ApplicationSettingsService.Snapshot("application.yml","revision",Map.of(WebFetchPreferences.AGENT,""),Map.of()));
  var settings=new WebFetchPreferences(new MockEnvironment());var controller=new WebFetchSettingsController(settings,service);var attributes=new RedirectAttributesModelMap();
  assertThat(controller.save("revision","Custom Browser",attributes)).isEqualTo("redirect:/settings");
  verify(service).save("revision",Map.of(WebFetchPreferences.AGENT,"Custom Browser"));assertThat(settings.agent()).isEqualTo("Custom Browser");assertThat(attributes.getFlashAttributes().get("webFetchSaved")).isEqualTo(true);
 }
 @Test void invalidHeadersAndStaleSettingsCannotChangeAgent()throws Exception{
  var service=mock(ApplicationSettingsService.class);when(service.read()).thenReturn(new ApplicationSettingsService.Snapshot("application.yml","new",Map.of(),Map.of()));var settings=new WebFetchPreferences(new MockEnvironment());var controller=new WebFetchSettingsController(settings,service);
  controller.save("old","Custom",new RedirectAttributesModelMap());controller.save("new","header\nInjected",new RedirectAttributesModelMap());controller.save("new","","file://server/share",new RedirectAttributesModelMap());verify(service,never()).save(any(),any());assertThat(settings.configured()).isEmpty();
 }
 @Test void yamlEditorAcceptsBrowserDefaultAndLongAgents(){
  Map<String,String> values=new LinkedHashMap<>();ApplicationSettingsService.SETTINGS.forEach(setting->values.put(setting.key(),setting.fallback()));
  values.put(WebFetchPreferences.AGENT,"Browser "+"X".repeat(300));String yaml=ApplicationSettingsService.update("myapp:\n  debug: false\n",values);assertThat(yaml).contains("Browser "+"X".repeat(300));
  values.put(WebFetchPreferences.AGENT,"");assertThat(ApplicationSettingsService.update(yaml,values)).contains("myapp.web-import.user-agent: ''");
 }
}
