package com.turkerozturk.richtext.editing;

import java.nio.file.*;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.*;

/** Request-specific browser identity; bookmark-only access scope is never inherited by pasted HTML. */
@Component
public class WebFetchPreferences {
    public static final String AGENT="myapp.web-import.user-agent";
    private final Environment environment;
    public static final String FILE_ROOT="myapp.web-bookmarks.file-root";
    private volatile String override;
    private volatile String rootOverride;
    public String configuredRoot(){return rootOverride!=null?rootOverride:environment.getProperty(FILE_ROOT,"");}
    public void applyRoot(String value){validateRoot(value);rootOverride=value;}
    static void validateRoot(String value){if(value==null||value.length()>160||value.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid file root");LocalSourcePaths.normalize(value);}
    public String effectiveRoot(){try{return LocalSourcePaths.root(configuredRoot()).toString();}catch(java.io.IOException|IllegalArgumentException error){return "";}}
    int directoryLimit(){return Math.max(1,Math.min(10000,environment.getProperty("myapp.web-bookmarks.max-directory-entries",Integer.class,1000)));}
    public WebFetchPreferences(Environment environment){this.environment=environment;}
    public String configured(){return override!=null?override:environment.getProperty(AGENT,"");}
    public void apply(String value){validate(value);override=value;}
    public static void validate(String value){if(value==null||value.length()>1024||value.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid user agent");}
    public String agent(){String value=configured();validate(value);return value.isBlank()?browserAgent():value;}
    static String browserAgent(){
        var attrs=RequestContextHolder.getRequestAttributes();
        String value=attrs instanceof ServletRequestAttributes web?web.getRequest().getHeader("User-Agent"):null;
        try{validate(value);return value.isBlank()?"SweetCherry":value;}catch(IllegalArgumentException invalid){return "SweetCherry";}
    }
    record Scope(boolean local,Path root){}
    private static final ThreadLocal<Scope> SCOPE=new ThreadLocal<>();
    static Scope scope(){return SCOPE.get();}
    static boolean administrator(){var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();return auth!=null&&auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"));}
    AutoCloseable bookmark(){
        Scope old=SCOPE.get();Path root=null;
        if(administrator())try{root=LocalSourcePaths.root(configuredRoot());}catch(java.io.IOException|IllegalArgumentException ignored){}
        SCOPE.set(new Scope(administrator()&&environment.getProperty("myapp.web-bookmarks.allow-local",Boolean.class,true),root));
        return ()->{if(old==null)SCOPE.remove();else SCOPE.set(old);};
    }
    static java.net.URI bookmarkUri(String value){
        try{
            value=LocalSourcePaths.normalize(value);
            if(value==null||value.length()>4091||value.chars().anyMatch(c->c<=32||c==127))throw new IllegalArgumentException();
            var uri=java.net.URI.create(value);String scheme=uri.getScheme()==null?"":uri.getScheme().toLowerCase(java.util.Locale.ROOT);
            if((uri.getPath()!=null&&uri.getPath().chars().anyMatch(Character::isISOControl))||(uri.getQuery()!=null&&uri.getQuery().chars().anyMatch(Character::isISOControl)))throw new IllegalArgumentException();
            if(scheme.equals("feed")||scheme.equals("rss"))return bookmarkUri(value.substring(value.indexOf(':')+1).startsWith("//")?"https:"+value.substring(value.indexOf(':')+1):value.substring(value.indexOf(':')+1));
            if(!java.util.Set.of("http","https","ftp","file").contains(scheme)||uri.getRawUserInfo()!=null)throw new IllegalArgumentException();
            if(scheme.equals("file")){if(uri.getRawAuthority()!=null&&!uri.getRawAuthority().isEmpty())throw new IllegalArgumentException();}
            else if(uri.getHost()==null||uri.getPort()==0||uri.getPort()>65535)throw new IllegalArgumentException();
            return java.net.URI.create(value.split("#",2)[0]);
        }catch(Exception invalid){throw new PublicWebFetcher.Problem("url");}
    }
}
