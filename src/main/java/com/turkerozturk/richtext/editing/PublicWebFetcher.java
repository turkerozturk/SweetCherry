package com.turkerozturk.richtext.editing;

import java.io.IOException;
import java.net.*;
import java.util.*;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;

/** No cookies, credentials, proxies or automatic redirects. Every connection uses checked DNS answers. */
@Component
class PublicWebFetcher {
    @FunctionalInterface interface AddressLookup { InetAddress[] resolve(String host) throws UnknownHostException; }
    private final AddressLookup lookup;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private WebFetchPreferences preferences;
    PublicWebFetcher() { this(InetAddress::getAllByName); }
    PublicWebFetcher(AddressLookup lookup) { this.lookup = Objects.requireNonNull(lookup); }
    static final class Budget {
        private int remaining=20_000_000;
        void take(int bytes){remaining-=bytes;if(remaining<0)throw new Problem("large");}
    }
    record Resource(byte[] bytes, URI uri, String type, String charset) { }
    static final class Problem extends RuntimeException {
        final String code;
        Problem(String code) { super(code); this.code=code; }
    }
    static URI allowedUri(String value) {
        try {
            if(value==null || value.length()>4091 || value.chars().anyMatch(c->c<=32 || c==127))throw new IllegalArgumentException();
            URI uri=URI.create(value);
            if(!Set.of("http","https").contains(uri.getScheme()) || uri.getHost()==null || uri.getRawUserInfo()!=null
                    || (uri.getPort()!=-1 && uri.getPort()!=(uri.getScheme().equals("https")?443:80)))throw new IllegalArgumentException();
            return URI.create(value.split("#",2)[0]);
        } catch(Exception error) { throw new Problem("url"); }
    }
    /** Rejects private/local, transition and reserved networks, not just RFC1918 addresses. */
    static boolean publicAddress(InetAddress address) {
        if(address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress())return false;
        byte[] b=address.getAddress();int a=b[0]&255,c=b[1]&255,d=b[2]&255;
        if(b.length==4)return a!=0 && a!=10 && a!=127 && a<224
                && !(a==100 && c>=64 && c<=127) && !(a==169 && c==254) && !(a==172 && c>=16 && c<=31)
                && !(a==192 && (c==168 || c==0 && (d==0 || d==2)))
                && !(a==198 && (c==18 || c==19 || c==51 && d==100)) && !(a==203 && c==0 && d==113);
        return (a&224)==32 && !(a==32 && c==2) // IPv6: global unicast only, excluding 6to4.
                && !(a==32 && c==1 && (d<2 || d==13 && (b[3]&255)==184));
    }
    static InetAddress[] checkedAddresses(String host) throws UnknownHostException {
        return checkedAddresses(host, InetAddress::getAllByName);
    }
    private static InetAddress[] checkedAddresses(String host, AddressLookup lookup) throws UnknownHostException {
        // Own the array before validating it; callers and resolvers cannot mutate the pin later.
        var addresses = lookup.resolve(host).clone();
        if(addresses.length==0 || Arrays.stream(addresses).anyMatch(a->a==null || !publicAddress(a)))throw new Problem("blocked");
        return addresses;
    }
    /** Only validated address sets can create a connector; callers cannot supply an unrelated resolver. */
    static final class PinnedDns implements DnsResolver {
        private final String hostname;
        private final InetAddress[] addresses;
        private PinnedDns(String hostname,InetAddress[] addresses){this.hostname=Objects.requireNonNull(hostname);this.addresses=addresses.clone();}
        String hostname(){return hostname;}
        private void enforceCurrentPolicy(){
            var scope=WebFetchPreferences.scope();boolean local=scope!=null&&scope.local()&&WebFetchPreferences.administrator();
            if(Arrays.stream(addresses).anyMatch(address->!permittedAddress(address,local)))throw new Problem("blocked");
        }
        private void checkHost(String host)throws UnknownHostException{if(!hostname.equalsIgnoreCase(host))throw new UnknownHostException("Unexpected import host");}
        public InetAddress[] resolve(String host)throws UnknownHostException{checkHost(host);return addresses.clone();}
        public String resolveCanonicalHostname(String host)throws UnknownHostException{checkHost(host);return hostname;}
    }
    static PinnedDns checkedDns(String hostname, AddressLookup lookup) throws UnknownHostException {
        return new PinnedDns(hostname,checkedAddresses(hostname,lookup));
    }
    Resource fetch(String value,int limit,long deadline,Budget budget) throws IOException {
        URI uri=targetUri(value);
        if(System.nanoTime()>deadline)throw new Problem("timeout");
        if(uri.getScheme().equalsIgnoreCase("file")||uri.getScheme().equalsIgnoreCase("ftp"))return localResource(uri,limit,deadline,budget);
        for(int redirects=0;redirects<=4;redirects++) {
            if(System.nanoTime()>deadline)throw new Problem("timeout");
            // Resolve and validate again at every redirect, including redirects to the same host.
            PinnedDns dns = targetDns(uri.getHost());
            Resource result = request(uri, dns, limit, deadline, budget);
            if(!result.type().equals("redirect"))return result;
            uri=targetUri(result.uri().toString());
            if(!Set.of("http","https").contains(uri.getScheme().toLowerCase(Locale.ROOT)))throw new Problem("url");
        }
        throw new Problem("network");
    }
    static URI targetUri(String value){return WebFetchPreferences.scope()==null?allowedUri(value):WebFetchPreferences.bookmarkUri(value);}
    private static boolean permittedAddress(InetAddress address,boolean local){
        return address!=null&&(publicAddress(address)||local&&(address.isLoopbackAddress()||address.isSiteLocalAddress()||(address.getAddress().length==16&&(address.getAddress()[0]&254)==252)));
    }
    private PinnedDns targetDns(String host)throws UnknownHostException{
        var scope=WebFetchPreferences.scope();
        if(scope==null||!scope.local())return checkedDns(host,lookup);
        return pinnedDns(host,h->{var addresses=lookup.resolve(h).clone();for(var address:addresses)
            if(!permittedAddress(address,true))throw new Problem("blocked");
            return addresses;});
    }
    private static PinnedDns pinnedDns(String host,AddressLookup lookup)throws UnknownHostException{
        var pinned=lookup.resolve(host).clone();if(pinned.length==0)throw new Problem("blocked");
        return new PinnedDns(host,pinned);
    }
    private Resource localResource(URI uri,int limit,long deadline,Budget budget)throws IOException{
        var scope=WebFetchPreferences.scope();if(scope==null)throw new Problem("blocked");
        java.io.InputStream input;String type;
        if(uri.getScheme().equalsIgnoreCase("file")){
            if(scope.root()==null)throw new Problem("blocked");
            var path=java.nio.file.Path.of(uri).toRealPath();if(!path.startsWith(scope.root()))throw new Problem("blocked");
            if(java.nio.file.Files.isDirectory(path)){
                byte[] listing=LocalDirectoryPreview.render(path,scope.root(),preferences==null?1000:preferences.directoryLimit(),limit,deadline);budget.take(listing.length);
                return new Resource(listing,path.toUri(),LocalDirectoryPreview.TYPE,"UTF-8");
            }
            if(!java.nio.file.Files.isRegularFile(path))throw new Problem("blocked");
            if(java.nio.file.Files.size(path)>limit)throw new Problem("large");type=java.nio.file.Files.probeContentType(path);input=java.nio.file.Files.newInputStream(path);
        }else{
            var resolver=targetDns(uri.getHost());var address=resolver.resolve(uri.getHost())[0];
            URI pinned;try{pinned=new URI("ftp",null,address.getHostAddress(),uri.getPort(),uri.getPath(),uri.getQuery(),null);}catch(URISyntaxException invalid){throw new Problem("url");}
            var connection=pinned.toURL().openConnection(java.net.Proxy.NO_PROXY);connection.setConnectTimeout(8000);connection.setReadTimeout(8000);connection.setUseCaches(false);
            type=java.net.URLConnection.guessContentTypeFromName(uri.getPath());input=connection.getInputStream();
        }
        try(input;var out=new java.io.ByteArrayOutputStream()){
            byte[] buffer=new byte[8192];int n;while((n=input.read(buffer))!=-1){if(System.nanoTime()>deadline)throw new Problem("timeout");budget.take(n);if(out.size()+n>limit)throw new Problem("large");out.write(buffer,0,n);}
            return new Resource(out.toByteArray(),uri,type==null?"text/html":type,null);
        }
    }
    /** One hop only. The connector receives the checked resolver, never a fresh DNS lookup. */
    @SuppressWarnings("deprecation") // Raw response is necessary: never drain an oversized/redirect body.
    Resource request(URI uri,PinnedDns dns,int limit,long deadline,Budget budget) throws IOException {
        // Revalidate policy at the actual HTTP sink. This also rejects direct connector calls
        // with non-HTTP schemes, credentials, disallowed ports or a different validated host.
        uri=targetUri(uri.toString());
        if(!Set.of("http","https").contains(uri.getScheme().toLowerCase(Locale.ROOT)))throw new Problem("url");
        if(uri.getHost()==null || !uri.getHost().equals(dns.hostname()))throw new Problem("blocked");
        dns.enforceCurrentPolicy();
        if(System.nanoTime()>deadline)throw new Problem("timeout");
        long remaining=Math.max(1,Math.min(8000,(deadline-System.nanoTime())/1_000_000));
        var timeout=Timeout.ofMilliseconds(remaining);
        var manager=PoolingHttpClientConnectionManagerBuilder.create().setDnsResolver(dns)
                .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(timeout).setSocketTimeout(timeout).build()).build();
        try(var client=HttpClients.custom().setConnectionManager(manager).disableRedirectHandling().disableCookieManagement()
                .disableAuthCaching().disableAutomaticRetries().disableContentCompression()
                .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(timeout).build())
                .setUserAgent(preferences==null?WebFetchPreferences.browserAgent():preferences.agent()).build()) {
            var get=new HttpGet(uri);get.setHeader("Accept","text/html,application/xhtml+xml,image/png,image/jpeg,image/webp,image/gif,image/*;q=0.8");
            try(var response=client.execute(get)) {
                try { return readResponse(response,uri,limit,deadline,budget,WebFetchPreferences.scope()!=null); }
                finally { response.close(org.apache.hc.core5.io.CloseMode.IMMEDIATE); }
            }
        }
    }
    static Resource readResponse(org.apache.hc.core5.http.ClassicHttpResponse response,URI current,int limit,long deadline,Budget budget) throws IOException {

        return readResponse(response,current,limit,deadline,budget,false);
    }
    static Resource readResponse(org.apache.hc.core5.http.ClassicHttpResponse response,URI current,int limit,long deadline,Budget budget,boolean bookmark) throws IOException {
        int code=response.getCode();
        if(Set.of(301,302,303,307,308).contains(code)) {
            var location=response.getFirstHeader("Location");
            if(location==null)throw new Problem("network");
            return new Resource(null,bookmark?WebFetchPreferences.bookmarkUri(current.resolve(location.getValue()).toString()):allowedUri(current.resolve(location.getValue()).toString()),"redirect",null);
        }
        if(code!=200 || response.getEntity()==null)throw new Problem("network");
        var entity=response.getEntity();
        if(entity.getContentLength()>limit)throw new Problem("large");
        var encoding=response.getFirstHeader("Content-Encoding");
        if(encoding!=null && !encoding.getValue().equalsIgnoreCase("identity"))throw new Problem("type");
        var header=response.getFirstHeader("Content-Type");
        var type=header==null?null:ContentType.parse(header.getValue());
        if(type==null || (!Set.of("text/html","application/xhtml+xml","text/plain","application/xml","text/xml","application/rss+xml","application/atom+xml","application/octet-stream").contains(type.getMimeType())&&!RasterImageNormalizer.MIME_TYPES.contains(type.getMimeType())))throw new Problem("type");
        try(var out=new java.io.ByteArrayOutputStream()) {
            var in=entity.getContent();
            byte[] buffer=new byte[8192];int n;
            while((n=in.read(buffer))!=-1) {
                if(System.nanoTime()>deadline)throw new Problem("timeout");
                budget.take(n);
                if(out.size()+n>limit)throw new Problem("large");out.write(buffer,0,n);
            }
            return new Resource(out.toByteArray(),current,type.getMimeType(),type.getCharset()==null?null:type.getCharset().name());
        }
    }
}
