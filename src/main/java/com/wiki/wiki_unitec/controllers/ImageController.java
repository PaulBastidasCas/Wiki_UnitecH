package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.security.RateLimiter;
import com.wiki.wiki_unitec.services.CloudinaryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final CloudinaryService cloudinaryService;
    private final RateLimiter rateLimiter;

    public ImageController(CloudinaryService cloudinaryService, RateLimiter rateLimiter) {
        this.cloudinaryService = cloudinaryService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file,
                                                           Principal principal) {
        rateLimiter.check("imagen", principal.getName(), 60, Duration.ofMinutes(15));
        return ResponseEntity.ok(Map.of("url", cloudinaryService.uploadImage(file)));
    }
}
