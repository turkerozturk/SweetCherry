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
    @PostMapping("/settings/web-fetch")
    public synchronized String save(@RequestParam String revision,@RequestParam(defaultValue="") String userAgent,RedirectAttributes attributes){
        try{
            WebFetchPreferences.validate(userAgent);var snapshot=settings.read();
            if(!snapshot.revision().equals(revision))throw new IllegalArgumentException("stale");
            var values=new java.util.LinkedHashMap<>(snapshot.values());values.put(WebFetchPreferences.AGENT,userAgent);
            settings.save(revision,values);preferences.apply(userAgent);attributes.addFlashAttribute("webFetchSaved",true);
        }catch(java.io.IOException|IllegalArgumentException error){attributes.addFlashAttribute("webFetchError",true);}
        return "redirect:/settings";
    }
}
