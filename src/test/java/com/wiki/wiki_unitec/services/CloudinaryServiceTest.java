package com.wiki.wiki_unitec.services;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CloudinaryServiceTest {

    @Test
    void recognizesImagesByTheirContent() {
        assertThat(CloudinaryService.isSupportedImage(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isTrue();
        assertThat(CloudinaryService.isSupportedImage(ascii("GIF89a..."))).isTrue();
        assertThat(CloudinaryService.isSupportedImage(ascii("RIFF0000WEBPVP8 "))).isTrue();

        assertThat(CloudinaryService.isSupportedImage(ascii("RIFF0000WAVEfmt "))).isFalse();
        assertThat(CloudinaryService.isSupportedImage(ascii("<svg onload='alert(1)'>"))).isFalse();
        assertThat(CloudinaryService.isSupportedImage(new byte[0])).isFalse();
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }
}
