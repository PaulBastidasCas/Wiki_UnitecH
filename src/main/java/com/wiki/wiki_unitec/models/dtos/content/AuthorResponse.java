package com.wiki.wiki_unitec.models.dtos.content;

import com.wiki.wiki_unitec.models.User;

/** Lo único de un usuario que ve cualquier visitante. */
public record AuthorResponse(Integer id, String userName, String profilePictureUrl) {

    public static AuthorResponse from(User user) {
        return new AuthorResponse(user.getId(), user.getUserName(), user.getProfilePictureUrl());
    }
}
