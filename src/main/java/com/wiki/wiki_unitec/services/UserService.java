package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.exceptions.ResourceNotFoundException;
import com.wiki.wiki_unitec.models.Rol;
import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.models.dtos.user.UserResponse;
import com.wiki.wiki_unitec.models.dtos.user.UserResponse.RoleResponse;
import com.wiki.wiki_unitec.repositories.RolRepository;
import com.wiki.wiki_unitec.repositories.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final int MAX_USERNAME = 50;

    private final UserRepository userRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RolRepository rolRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> getActiveUsers() {
        return userRepository.findByIsActiveTrueOrderById().stream().map(UserResponse::from).toList();
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAllByOrderById().stream().map(UserResponse::from).toList();
    }

    public List<RoleResponse> getRoles() {
        return rolRepository.findAll(Sort.by("id")).stream()
                .map(role -> new RoleResponse(role.getId(), role.getName()))
                .toList();
    }

    public UserResponse getUserByEmail(String email) {
        return UserResponse.from(findByEmail(email));
    }

    /** Un valor null o vacío deja el campo como estaba. */
    @Transactional
    public UserResponse updateProfile(String email, String newUsername, String newPictureUrl) {
        User user = findByEmail(email);

        if (newUsername != null && !newUsername.isBlank()) {
            String username = newUsername.strip();
            if (username.length() > MAX_USERNAME) {
                throw new BadRequestException("El nombre de usuario no puede superar los 50 caracteres");
            }
            if (!username.equals(user.getUserName()) && userRepository.existsByUserName(username)) {
                throw new BadRequestException("Ese nombre de usuario ya está en uso");
            }
            user.setUserName(username);
        }
        if (newPictureUrl != null) {
            user.setProfilePictureUrl(newPictureUrl);
        }
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUserRole(Integer userId, Integer roleId, Actor admin) {
        User user = findOther(userId, admin);
        Rol role = rolRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Rol no encontrado"));
        user.setRole(role);
        user.revokeTokens();
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUserStatus(Integer userId, boolean active, Actor admin) {
        User user = findOther(userId, admin);
        user.setIsActive(active);
        user.revokeTokens();
        return UserResponse.from(user);
    }

    @Transactional
    public void adminResetPassword(Integer userId, String newPassword) {
        User user = findById(userId);
        user.setPassword(passwordEncoder.encode(newPassword));
        user.revokeTokens();
    }

    /** Nadie cambia su propio rol o estado: así siempre queda al menos un administrador activo. */
    private User findOther(Integer userId, Actor admin) {
        User user = findById(userId);
        if (user.getEmail().equals(admin.email())) {
            throw new BadRequestException("No puedes cambiar tu propio rol ni tu propio estado");
        }
        return user;
    }

    private User findById(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }
}
