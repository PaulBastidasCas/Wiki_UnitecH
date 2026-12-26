package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.dtos.user.AdminPasswordRequest;
import com.wiki.wiki_unitec.models.dtos.user.UpdateRoleRequest;
import com.wiki.wiki_unitec.models.dtos.user.UpdateStatusRequest;
import com.wiki.wiki_unitec.models.dtos.user.UserResponse;
import com.wiki.wiki_unitec.models.dtos.user.UserResponse.RoleResponse;
import com.wiki.wiki_unitec.services.Actor;
import com.wiki.wiki_unitec.services.CloudinaryService;
import com.wiki.wiki_unitec.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;

/** Todo es solo para administradores, salvo /me y /profile. Las reglas están en SecurityConfig. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final CloudinaryService cloudinaryService;

    public UserController(UserService userService, CloudinaryService cloudinaryService) {
        this.userService = userService;
        this.cloudinaryService = cloudinaryService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(Principal principal) {
        return ResponseEntity.ok(userService.getUserByEmail(principal.getName()));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(@RequestParam(required = false) String username,
                                                      @RequestParam(required = false) MultipartFile profilePicture,
                                                      Principal principal) {
        // La subida va antes de la transacción, para no retener una conexión mientras responde Cloudinary.
        String pictureUrl = profilePicture == null || profilePicture.isEmpty()
                ? null
                : cloudinaryService.uploadImage(profilePicture);
        return ResponseEntity.ok(userService.updateProfile(principal.getName(), username, pictureUrl));
    }

    @GetMapping("/active")
    public ResponseEntity<List<UserResponse>> getActiveUsers() {
        return ResponseEntity.ok(userService.getActiveUsers());
    }

    @GetMapping("/all")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/roles")
    public ResponseEntity<List<RoleResponse>> getRoles() {
        return ResponseEntity.ok(userService.getRoles());
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<UserResponse> updateRole(@PathVariable Integer id,
                                                   @Valid @RequestBody UpdateRoleRequest request,
                                                   Authentication authentication) {
        return ResponseEntity.ok(userService.updateUserRole(id, request.roleId(), Actor.from(authentication)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<UserResponse> updateStatus(@PathVariable Integer id,
                                                     @Valid @RequestBody UpdateStatusRequest request,
                                                     Authentication authentication) {
        return ResponseEntity.ok(userService.updateUserStatus(id, request.isActive(), Actor.from(authentication)));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> adminResetPassword(@PathVariable Integer id,
                                                   @Valid @RequestBody AdminPasswordRequest request) {
        userService.adminResetPassword(id, request.newPassword());
        return ResponseEntity.ok().build();
    }
}
