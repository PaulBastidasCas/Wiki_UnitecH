package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageUrlPolicyTest {

    private final ImageUrlPolicy policy = new ImageUrlPolicy("demo");

    @Test
    void acceptsImagesFromOurAccount() {
        assertThat(policy.isAllowed("https://res.cloudinary.com/demo/image/upload/v1/foto.jpg")).isTrue();
        assertThatCode(() -> policy.check(null)).doesNotThrowAnyException();
        assertThatCode(() -> policy.check(" ")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://res.cloudinary.com/demo/image/upload/a.jpg",
            "https://res.cloudinary.com/otra/image/upload/a.jpg",
            "https://res.cloudinary.com/demo/image/fetch/http://localhost/",
            "https://res.cloudinary.com/demo/image/upload/../fetch/x",
            "https://res.cloudinary.com/demo/image/upload/%2e%2e/fetch/x",
            "https://res.cloudinary.com.atacante.com/demo/image/upload/a.jpg",
            "https://res.cloudinary.com@169.254.169.254/demo/image/upload/a.jpg",
            "https://res.cloudinary.com:8443/demo/image/upload/a.jpg",
            "http://169.254.169.254/latest/meta-data/",
            "http://localhost:8080/actuator",
            "file:///etc/passwd",
            "/etc/passwd",
            "no es una url"
    })
    void rejectsEverythingElse(String url) {
        assertThat(policy.isAllowed(url)).isFalse();
        assertThatThrownBy(() -> policy.check(url)).isInstanceOf(BadRequestException.class);
    }
}
