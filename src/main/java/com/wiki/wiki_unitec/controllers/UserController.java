package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.services.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;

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

    @GetMapping("/all")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<User> updateRole(@PathVariable Integer id, @RequestBody Map<String, Integer> body) {
        return ResponseEntity.ok(userService.updateUserRole(id, body.get("roleId")));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<User> updateStatus(@PathVariable Integer id, @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(userService.updateUserStatus(id, body.get("isActive")));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> adminResetPassword(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        userService.adminResetPassword(id, body.get("newPassword"));
        return ResponseEntity.ok().build();
    }
}