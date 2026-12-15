package com.penultimate.sysops.web;

import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under {@code sysops.ui}. The theme is "dark" or "light"; anything else falls back to dark. */
@ConfigurationProperties(prefix = "sysops.ui")
record UiProperties(String theme) {

    static final String DARK = "dark";
    static final String LIGHT = "light";

    UiProperties {
        theme = theme == null ? DARK : theme.trim().toLowerCase(Locale.ROOT);
        if (!LIGHT.equals(theme)) {
            theme = DARK;
        }
    }
}
