package com.wiki.wiki_unitec.models.dtos.user;

import com.wiki.wiki_unitec.validation.ValidPassword;

public record AdminPasswordRequest(
    @ValidPassword String newPassword
) {}
