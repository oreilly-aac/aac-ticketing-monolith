package com.penultimate.sysops.web;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves {@code /config.js}, loaded by index.html before the React bundle. It
 * exposes deployment-time settings (the Helm value {@code ui.theme}) to the page
 * as {@code window.SYSOPS_CONFIG}.
 */
@RestController
@EnableConfigurationProperties(UiProperties.class)
class UiConfigController {

    private final UiProperties ui;

    UiConfigController(UiProperties ui) {
        this.ui = ui;
    }

    @GetMapping(value = "/config.js", produces = "text/javascript")
    ResponseEntity<String> configScript() {
        var script = "window.SYSOPS_CONFIG = " + json() + ";\n";
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("text/javascript;charset=UTF-8"))
                .body(script);
    }

    @GetMapping(value = "/api/config", produces = MediaType.APPLICATION_JSON_VALUE)
    String config() {
        return json();
    }

    private String json() {
        return "{\"theme\":\"" + ui.theme() + "\"}";
    }
}
