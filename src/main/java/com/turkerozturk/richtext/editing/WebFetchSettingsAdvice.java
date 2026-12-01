package com.turkerozturk.richtext.editing;

import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import com.turkerozturk.settings.SettingsController;
import com.turkerozturk.settings.editing.ApplicationSettingsService;

@ControllerAdvice(assignableTypes=SettingsController.class)
public class WebFetchSettingsAdvice {
    private final WebFetchPreferences preferences;
    private final ApplicationSettingsService settings;
    public WebFetchSettingsAdvice(WebFetchPreferences preferences,ApplicationSettingsService settings){this.preferences=preferences;this.settings=settings;}
    @ModelAttribute public void preferences(Model model){
        model.addAttribute("webFetchFileRoot",preferences.configuredRoot());model.addAttribute("webFetchEffectiveRoot",preferences.effectiveRoot());
        model.addAttribute("webFetchAgent",preferences.configured());model.addAttribute("webFetchBrowser",WebFetchPreferences.browserAgent());
        try{model.addAttribute("webFetchRevision",settings.read().revision());}catch(java.io.IOException|IllegalArgumentException ignored){}
    }
}
