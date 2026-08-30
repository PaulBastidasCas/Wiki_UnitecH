package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.services.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/active")
    public ResponseEntity<List<User>> getActiveUsers() {
        return ResponseEntity.ok(userService.getActiveUsers());
    }

    @PutMapping("/profile")
    public ResponseEntity<User> updateProfile(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) MultipartFile profilePicture,
            Principal principal 
    ) throws IOException {
        return ResponseEntity.ok(userService.updateProfile(principal.getName(), username, profilePicture));
    }

    @GetMapping("/me")
    public ResponseEntity<User> getCurrentUser(Principal principal) {
        User user = userService.getUserByEmail(principal.getName()); 
        return ResponseEntity.ok(user);
    }
}