package com.penultimate.sysops.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UiPropertiesTest {

    @Test
    void defaultsToDark() {
        assertThat(new UiProperties(null).theme()).isEqualTo("dark");
        assertThat(new UiProperties("").theme()).isEqualTo("dark");
        assertThat(new UiProperties("neon").theme()).isEqualTo("dark");
    }

    @Test
    void acceptsLightCaseInsensitively() {
        assertThat(new UiProperties("light").theme()).isEqualTo("light");
        assertThat(new UiProperties(" LIGHT ").theme()).isEqualTo("light");
    }
}
