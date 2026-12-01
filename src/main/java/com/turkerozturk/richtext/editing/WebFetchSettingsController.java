package com.turkerozturk.richtext.editing;

import com.turkerozturk.settings.editing.ApplicationSettingsService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller @PreAuthorize("hasRole('ADMIN')")
public class WebFetchSettingsController {
    private final WebFetchPreferences preferences;
    private final ApplicationSettingsService settings;
    public WebFetchSettingsController(WebFetchPreferences preferences,ApplicationSettingsService settings){this.preferences=preferences;this.settings=settings;}
    public String save(String revision,String userAgent,RedirectAttributes attributes){return save(revision,userAgent,null,attributes);}
    @PostMapping("/settings/web-fetch")
    public synchronized String save(@RequestParam String revision,@RequestParam(defaultValue="") String userAgent,@RequestParam(required=false) String fileRoot,RedirectAttributes attributes){
        try{
            WebFetchPreferences.validate(userAgent);if(fileRoot!=null){WebFetchPreferences.validateRoot(fileRoot);LocalSourcePaths.root(fileRoot);}
            var snapshot=settings.read();
            if(!snapshot.revision().equals(revision))throw new IllegalArgumentException("stale");
            var values=new java.util.LinkedHashMap<>(snapshot.values());values.put(WebFetchPreferences.AGENT,userAgent);if(fileRoot!=null)values.put(WebFetchPreferences.FILE_ROOT,fileRoot);
            settings.save(revision,values);preferences.apply(userAgent);if(fileRoot!=null)preferences.applyRoot(fileRoot);attributes.addFlashAttribute("webFetchSaved",true);
        }catch(java.io.IOException|IllegalArgumentException error){attributes.addFlashAttribute("webFetchError",true);}
        return "redirect:/settings";
    }
}
