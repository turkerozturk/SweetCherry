package com.turkerozturk.richtext.editing;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.web.context.request.*;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebFetchPreferencesTest {
 @TempDir Path directory;
 @AfterEach void clear(){SecurityContextHolder.clearContext();RequestContextHolder.resetRequestAttributes();}
 void admin(){SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin","", "ROLE_ADMIN"));}
 @Test void anonymousFtpDownloadsBoundedHtmlWithoutAcceptingCredentials()throws Exception{
  admin();var preferences=new WebFetchPreferences(new MockEnvironment());
  assertThatThrownBy(()->WebFetchPreferences.bookmarkUri("ftp://name:password@example.org/file")).isInstanceOf(PublicWebFetcher.Problem.class);
  assertThatThrownBy(()->WebFetchPreferences.bookmarkUri("ftp://example.org/a%0d%0aDELE%20file")).isInstanceOf(PublicWebFetcher.Problem.class);
  var commands=new java.util.concurrent.CopyOnWriteArrayList<String>();
  try(var control=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress())){
   var executor=java.util.concurrent.Executors.newSingleThreadExecutor();
   var worker=executor.submit(()->{
    try(var socket=control.accept();var reader=new java.io.BufferedReader(new java.io.InputStreamReader(socket.getInputStream(),java.nio.charset.StandardCharsets.US_ASCII));var writer=new java.io.PrintWriter(socket.getOutputStream(),true,java.nio.charset.StandardCharsets.US_ASCII)){
     socket.setSoTimeout(5000);writer.print("220 Ready\r\n");writer.flush();java.net.ServerSocket data=null;String line;
     try{while((line=reader.readLine())!=null){commands.add(line);String command=line.split(" ",2)[0];
      switch(command){
       case "USER"->writer.print("331 Password\r\n");case "PASS"->writer.print("230 Logged in\r\n");
       case "TYPE","OPTS"->writer.print("200 OK\r\n");case "CWD"->writer.print("250 OK\r\n");case "SIZE"->writer.print("213 16\r\n");
       case "EPSV"->{if(line.equals("EPSV ALL"))writer.print("200 OK\r\n");else{data=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress());data.setSoTimeout(5000);writer.print("229 Passive (|||"+data.getLocalPort()+"|)\r\n");}}
       case "PASV"->{data=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress());data.setSoTimeout(5000);int port=data.getLocalPort();writer.print("227 Passive (127,0,0,1,"+(port/256)+","+(port%256)+")\r\n");}
       case "RETR"->{writer.print("150 Opening\r\n");writer.flush();try(var transfer=data.accept()){transfer.getOutputStream().write("<p>FTP page</p>".getBytes(java.nio.charset.StandardCharsets.UTF_8));}writer.print("226 Complete\r\n");}
       case "QUIT"->{writer.print("221 Bye\r\n");writer.flush();return;}
       default->writer.print("200 OK\r\n");
      }writer.flush();
     }}finally{if(data!=null)data.close();}
    }catch(java.io.IOException error){throw new java.io.UncheckedIOException(error);}
   });
   try(var scope=preferences.bookmark()){
    var result=new PublicWebFetcher().fetch("ftp://127.0.0.1:"+control.getLocalPort()+"/page.html",1000,System.nanoTime()+15_000_000_000L,new PublicWebFetcher.Budget());
    assertThat(new String(result.bytes(),java.nio.charset.StandardCharsets.UTF_8)).contains("FTP page");
   }finally{executor.shutdownNow();}
   worker.get(10,java.util.concurrent.TimeUnit.SECONDS);assertThat(commands).anyMatch(command->command.startsWith("RETR "));
  }
 }
 @Test void browserAgentIsDefaultAndCustomValuesRejectHeaderInjection(){
  var request=new MockHttpServletRequest();request.addHeader("User-Agent","Firefox test");RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
  var settings=new WebFetchPreferences(new MockEnvironment());assertThat(settings.agent()).isEqualTo("Firefox test");settings.apply("Custom agent");assertThat(settings.agent()).isEqualTo("Custom agent");
  settings.apply("");assertThat(settings.agent()).isEqualTo("Firefox test");assertThatThrownBy(()->settings.apply("agent\r\nCookie: secret")).isInstanceOf(IllegalArgumentException.class);
  assertThatThrownBy(()->settings.apply("x".repeat(1025))).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void localhostHtmlAndGifUseTheSameBrowserAgentAndRemainInert()throws Exception{
  admin();var agents=new ArrayList<String>();var image=new java.awt.image.BufferedImage(2,2,java.awt.image.BufferedImage.TYPE_INT_RGB);var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"gif",bytes);
  var server=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/",exchange->{agents.add(exchange.getRequestHeaders().getFirst("User-Agent"));boolean png=exchange.getRequestURI().getPath().equals("/image.gif");byte[] body=png?bytes.toByteArray():"<article><p>Hello</p><img src='/image.gif'><table><tr><td>Cell</td></tr></table><script>bad()</script></article>".getBytes(java.nio.charset.StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type",png?"image/gif":"text/html;charset=UTF-8");exchange.sendResponseHeaders(200,body.length);try(var output=exchange.getResponseBody()){output.write(body);}});server.start();
  try{
   var request=new MockHttpServletRequest();request.addHeader("User-Agent","Browser localhost integration");RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
   var settings=new WebFetchPreferences(new MockEnvironment());var fetcher=new PublicWebFetcher();ReflectionTestUtils.setField(fetcher,"preferences",settings);
   var uploads=mock(EmbeddedUploadPolicy.class);when(uploads.fileBytes()).thenReturn(9_000_000);var importer=new WebContentImportService(fetcher,uploads);
   String url="http://localhost:"+server.getAddress().getPort()+"/";
   assertThatThrownBy(()->importer.load(url)).isInstanceOf(PublicWebFetcher.Problem.class);
   try(var scope=settings.bookmark()){
    var result=importer.load(url);assertThat(result.images()).hasSize(1);assertThat(result.html()).contains("<table>","Cell","data-import-image").doesNotContain("<script");
    assertThat(agents).containsOnly("Browser localhost integration");settings.apply("Custom localhost");agents.clear();importer.load(url);assertThat(agents).containsOnly("Custom localhost");
   }
   assertThat(WebFetchPreferences.scope()).isNull();
  }finally{server.stop(0);}
 }
 @Test void fileAccessIsLimitedToTheConfiguredCanonicalRootAndAdministrator()throws Exception{
  admin();Path root=Files.createDirectory(directory.resolve("root"));Path page=root.resolve("page.html");Files.writeString(page,"<p>Local page</p>");Path outside=directory.resolve("secret.html");Files.writeString(outside,"SECRET");
  var settings=new WebFetchPreferences(new MockEnvironment().withProperty("myapp.web-bookmarks.file-root",root.toString()));var fetcher=new PublicWebFetcher();
  try(var scope=settings.bookmark()){
   assertThat(new String(fetcher.fetch(page.toUri().toString(),1000,System.nanoTime()+1_000_000_000,new PublicWebFetcher.Budget()).bytes())).contains("Local page");
   assertThatThrownBy(()->fetcher.fetch(outside.toUri().toString(),1000,System.nanoTime()+1_000_000_000,new PublicWebFetcher.Budget())).isInstanceOf(PublicWebFetcher.Problem.class);
  }
  SecurityContextHolder.clearContext();try(var scope=settings.bookmark()){
   assertThatThrownBy(()->fetcher.fetch(page.toUri().toString(),1000,System.nanoTime()+1_000_000_000,new PublicWebFetcher.Budget())).isInstanceOf(PublicWebFetcher.Problem.class);
  }
 }
}
