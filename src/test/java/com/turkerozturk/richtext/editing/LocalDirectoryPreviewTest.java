package com.turkerozturk.richtext.editing;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalDirectoryPreviewTest {
 @TempDir Path directory;
 @AfterEach void clear(){SecurityContextHolder.clearContext();LocaleContextHolder.resetLocaleContext();}
 void admin(){SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin","","ROLE_ADMIN"));}
 @Test void normalizesFirefoxStyleWindowsPathsAndEscapesSpacesUnicodeAndFragmentCharacters(){
  assertThat(WebFetchPreferences.bookmarkUri("C:\\PROJELERIM\\GITHUBSWEETCHERRY\\SweetCherry").toString()).isEqualTo("file:///C:/PROJELERIM/GITHUBSWEETCHERRY/SweetCherry");
  assertThat(WebFetchPreferences.bookmarkUri("C:\\tmp\\Türkçe name#1.html").toString()).isEqualTo("file:///C:/tmp/T%C3%BCrk%C3%A7e%20name%231.html");
  assertThat(WebFetchPreferences.bookmarkUri("file:///C:/My Notes/Türkçe.txt").toString()).isEqualTo("file:///C:/My%20Notes/T%C3%BCrk%C3%A7e.txt");
  assertThat(WebFetchPreferences.bookmarkUri("C:/tmp").toString()).isEqualTo("file:///C:/tmp");
  assertThatThrownBy(()->WebFetchPreferences.bookmarkUri("\\\\server\\share")).isInstanceOf(PublicWebFetcher.Problem.class);
  assertThatThrownBy(()->WebFetchPreferences.bookmarkUri("file://server/share")).isInstanceOf(PublicWebFetcher.Problem.class);
 }
 @Test void blankRootUsesWorkingDirectoryAndConfiguredRootAlsoAcceptsAFileUri()throws Exception{
  admin();var preferences=new WebFetchPreferences(new MockEnvironment());
  assertThat(preferences.effectiveRoot()).isEqualTo(Path.of("").toRealPath().toString());
  try(var scope=preferences.bookmark()){assertThat(WebFetchPreferences.scope().root()).isEqualTo(Path.of("").toRealPath());}
  preferences.applyRoot(directory.toUri().toString());
  try(var scope=preferences.bookmark()){assertThat(WebFetchPreferences.scope().root()).isEqualTo(directory.toRealPath());}
  SecurityContextHolder.clearContext();try(var scope=preferences.bookmark()){assertThat(WebFetchPreferences.scope().root()).isNull();}
 }
 @Test void directoryMetadataIsBoundedLocalizedAndRenderedWithoutReadingFileContents()throws Exception{
  admin();Files.createDirectory(directory.resolve("Folder"));Files.writeString(directory.resolve("note.html"),"SECRET CONTENT");Files.writeString(directory.resolve("Türkçe.txt"),"hello");
  var preferences=new WebFetchPreferences(new MockEnvironment().withProperty(WebFetchPreferences.FILE_ROOT,directory.toUri().toString()));
  var fetcher=new PublicWebFetcher();ReflectionTestUtils.setField(fetcher,"preferences",preferences);
  var uploads=mock(EmbeddedUploadPolicy.class);when(uploads.fileBytes()).thenReturn(9_000_000);var importer=new WebContentImportService(fetcher,uploads);
  for(var locale:List.of(Locale.ENGLISH,Locale.forLanguageTag("tr"))){
   LocaleContextHolder.setLocale(locale);
   try(var scope=preferences.bookmark()){
    var result=importer.load(directory.toUri().toString());var html=WebBookmarkService.document(result);var doc=org.jsoup.Jsoup.parse(html);
    assertThat(doc.select("tbody tr")).hasSize(3);assertThat(doc.select("tbody tr").get(0).text()).startsWith("Folder");
    assertThat(doc.text()).contains("note.html","Türkçe.txt",locale.getLanguage().equals("tr")?"Klasör içeriği":"Directory contents").doesNotContain("SECRET CONTENT");
    assertThat(doc.select("a,script")).isEmpty();assertThat(result.images()).isEmpty();
   }
  }
  var limited=new WebFetchPreferences(new MockEnvironment().withProperty(WebFetchPreferences.FILE_ROOT,directory.toString()).withProperty("myapp.web-bookmarks.max-directory-entries","1"));
  ReflectionTestUtils.setField(fetcher,"preferences",limited);
  try(var scope=limited.bookmark()){
   var result=importer.load(directory.toUri().toString());assertThat(org.jsoup.Jsoup.parse(result.html()).select("tbody tr")).hasSize(1);assertThat(result.html()).contains("1");
  }
 }
 @Test void emptyDirectoriesAndDeniedPathsStayInsideTheRoot()throws Exception{
  admin();Path root=Files.createDirectory(directory.resolve("root"));Path outside=Files.createDirectory(directory.resolve("outside"));Files.writeString(outside.resolve("secret"),"SECRET");
  var settings=new WebFetchPreferences(new MockEnvironment().withProperty(WebFetchPreferences.FILE_ROOT,root.toString()));
  try(var scope=settings.bookmark()){
   var resource=new PublicWebFetcher().fetch(root.toUri().toString(),20000,System.nanoTime()+1_000_000_000L,new PublicWebFetcher.Budget());
   assertThat(resource.type()).isEqualTo(LocalDirectoryPreview.TYPE);assertThat(org.jsoup.Jsoup.parse(new String(resource.bytes(),java.nio.charset.StandardCharsets.UTF_8)).select("tbody tr")).isEmpty();
   assertThatThrownBy(()->new PublicWebFetcher().fetch(outside.toUri().toString(),20000,System.nanoTime()+1_000_000_000L,new PublicWebFetcher.Budget())).isInstanceOf(PublicWebFetcher.Problem.class);
  }
 }
}
