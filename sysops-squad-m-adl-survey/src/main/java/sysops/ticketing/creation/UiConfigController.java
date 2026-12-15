package sysops.ticketing.creation;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes deployment-level UI settings to the single-page app. The theme comes from the
 * {@code SYSOPS_UI_THEME} environment variable, which the Helm chart sets from {@code ui.theme}.
 */
@RestController
public class UiConfigController {

    private final String theme;

    public UiConfigController(@Value("${sysops.ui.theme:dark}") String theme) {
        this.theme = "light".equalsIgnoreCase(theme.trim()) ? "light" : "dark";
    }

    @GetMapping("/api/ui-config")
    public Map<String, String> uiConfig() {
        return Map.of("theme", theme);
    }
}
