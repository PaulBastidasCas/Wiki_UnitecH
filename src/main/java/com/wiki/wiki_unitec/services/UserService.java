package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.ResourceNotFoundException;
import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final CloudinaryService cloudinaryService;

    public UserService(UserRepository userRepository, CloudinaryService cloudinaryService) {
        this.userRepository = userRepository;
        this.cloudinaryService = cloudinaryService;
    }

    public List<User> getActiveUsers() {
        return userRepository.findByIsActiveTrue();
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con el email: " + email));
    }

    @Transactional
    public User updateProfile(String email, String newUsername, MultipartFile profilePicture) throws IOException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (newUsername != null && !newUsername.isBlank()) {
            user.setUserName(newUsername);
        }

        if (profilePicture != null && !profilePicture.isEmpty()) {
            String imageUrl = cloudinaryService.uploadImage(profilePicture);
            user.setProfilePictureUrl(imageUrl);
        }

        return userRepository.save(user);
    }
}