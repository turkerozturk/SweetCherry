package com.turkerozturk.richtext.editing;

import com.turkerozturk.multipledatabases.RequiresTenant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiresTenant
@PreAuthorize("hasRole('ADMIN')")
public class WebContentImportController {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private WebFetchPreferences preferences;
    private final RichTextEditingService editing;
    private final WebContentImportService importer;
    @Value("${myapp.web-import-enabled:true}") private boolean enabled=true;
    public WebContentImportController(RichTextEditingService editing,WebContentImportService importer){this.editing=editing;this.importer=importer;}
    @PostMapping("/nodes/richtext/import/{id}")
    public WebContentImportService.Result load(@PathVariable long id,@RequestParam String url) {
        if(!enabled)throw new PublicWebFetcher.Problem("disabled");
        editing.open(id); // ADMIN + selected tenant + writable CTB/node, same checks as the editor.
        if(preferences==null)return importer.load(url);
        try(var scope=preferences.bookmark()){return importer.load(url);}
        catch(RuntimeException error){throw error;}catch(Exception error){throw new PublicWebFetcher.Problem("network");}
    }
    @PostMapping("/nodes/richtext/import/{id}/clipboard")
    public WebContentImportService.Result clipboard(@PathVariable long id,@RequestParam String html) {
        if(!enabled)throw new PublicWebFetcher.Problem("disabled");
        editing.open(id);
        return importer.loadClipboard(html);
    }
    @ExceptionHandler(PublicWebFetcher.Problem.class)
    ResponseEntity<java.util.Map<String,String>> failed(PublicWebFetcher.Problem error) {
        return ResponseEntity.status(error.code.equals("busy")?429:422).body(java.util.Map.of("error",error.code));
    }
}
