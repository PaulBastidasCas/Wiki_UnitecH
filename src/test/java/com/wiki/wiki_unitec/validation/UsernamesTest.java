package com.wiki.wiki_unitec.validation;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UsernamesTest {

    @Test
    void readableNamesAreAccepted() {
        for (String name : List.of("paul2", "Daniela García", "ana_maría.99", "O'Connor-Ruiz", "1755825203", "李明")) {
            assertThat(Usernames.check("  " + name + " ")).isEqualTo(name);
        }
    }

    @Test
    void namesThatCannotBeReadAreRejected() {
        for (String name : List.of("", "   ", "\u3164", "\u2800\u2800", "a\u200Bb", "a\u3164", "...", "<b>", "x".repeat(51))) {
            assertThatThrownBy(() -> Usernames.check(name)).as(name).isInstanceOf(BadRequestException.class);
        }
    }
}
