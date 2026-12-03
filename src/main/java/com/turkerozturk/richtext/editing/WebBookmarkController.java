package com.turkerozturk.richtext.editing;

import com.turkerozturk.multipledatabases.RequiresTenant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController @RequiresTenant
public class WebBookmarkController {
    private final WebBookmarkService service;
    @org.springframework.beans.factory.annotation.Autowired private WebBookmarkSnapshotService snapshots;
    @Value("${myapp.web-bookmarks-enabled:true}") private boolean enabled=true;
    public WebBookmarkController(WebBookmarkService service){this.service=service;}
    @GetMapping("/nodes/web-bookmarks/{id}")
    public ResponseEntity<?> preview(@PathVariable long id,@RequestParam String _tenantView){
        if(!enabled)return error(404,"disabled");
        try{return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.load(id));}
        catch(PublicWebFetcher.Problem problem){return error(problem.code.equals("busy")?429:422,problem.code);}
        catch(ResponseStatusException unavailable){return error(unavailable.getStatusCode().value(),"missing");}
    }
    @GetMapping("/nodes/web-bookmarks/{id}/source")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> source(@PathVariable long id,@RequestParam String _tenantView){
        if(!enabled)return error(404,"disabled");return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(snapshots.source(id));
    }
    @PostMapping("/nodes/web-bookmarks/{id}/refresh")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> refresh(@PathVariable long id,@RequestParam String _tenantView,@RequestParam String revision,@RequestParam boolean confirmed,jakarta.servlet.http.HttpSession session){
        if(!enabled)return error(404,"disabled");if(!confirmed)return error(400,"confirmation");
        var source=snapshots.source(id);if(!source.revision().equals(revision))return error(409,"changed");
        try{var imported=service.download(source.url());if(!current(session,_tenantView))return error(409,"changed");snapshots.save(id,revision,imported);return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("saved",true,"skippedImages",imported.skippedImages()));}
        catch(PublicWebFetcher.Problem problem){return error(problem.code.equals("busy")?429:422,problem.code);}
    }
    @PostMapping("/nodes/web-bookmarks/{id}/snapshot")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> duplicateSnapshot(@PathVariable long id,@RequestParam String _tenantView,@RequestParam String revision,
            @RequestParam boolean confirmed,jakarta.servlet.http.HttpSession session){
        if(!enabled)return error(404,"disabled");if(!confirmed)return error(400,"confirmation");
        var source=snapshots.source(id);if(!source.revision().equals(revision))return error(409,"changed");
        try {
            var imported=source.empty()?service.download(source.url()):null;
            if(!current(session,_tenantView))return error(409,"changed");
            long child=snapshots.duplicateSnapshot(id,revision,imported);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("saved",true,"nodeId",Long.toString(child),"skippedImages",imported==null?0:imported.skippedImages()));
        }catch(PublicWebFetcher.Problem problem){return error(problem.code.equals("busy")?429:422,problem.code);}
    }
    private boolean current(jakarta.servlet.http.HttpSession session,String token){
        try{return token.equals(session.getAttribute(com.turkerozturk.multipledatabases.TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN));}catch(IllegalStateException expired){return false;}
    }
    private ResponseEntity<?> error(int status,String code){return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(Map.of("error",code));}
}
