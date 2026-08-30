package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.models.dtos.auth.AuthResponse;
import com.wiki.wiki_unitec.models.dtos.auth.LoginRequest;
import com.wiki.wiki_unitec.models.dtos.auth.RegisterRequest;
import com.wiki.wiki_unitec.models.dtos.auth.VerifyRequest;
import com.wiki.wiki_unitec.models.Rol;
import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.models.VerificationCode;
import com.wiki.wiki_unitec.repositories.RolRepository;
import com.wiki.wiki_unitec.repositories.UserRepository;
import com.wiki.wiki_unitec.repositories.VerificationCodeRepository;
import com.wiki.wiki_unitec.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RolRepository rolRepository;
    private final VerificationCodeRepository codeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository, RolRepository rolRepository,
            VerificationCodeRepository codeRepository, PasswordEncoder passwordEncoder,
            JwtService jwtService, AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService, EmailService emailService) {
        this.userRepository = userRepository;
        this.rolRepository = rolRepository;
        this.codeRepository = codeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.emailService = emailService;
    }

    @Transactional
    public String register(RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalArgumentException("El email ya está registrado");
        }

        Rol role = rolRepository.findByName("USER")
                .orElseThrow(() -> new RuntimeException("Rol no encontrado en la base de datos"));

        User user = new User();
        user.setUserName(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        userRepository.save(user);

        String code = String.format("%06d", new Random().nextInt(999999));
        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setEmail(user.getEmail());
        verificationCode.setCode(code);
        verificationCode.setExpiresAt(LocalDateTime.now().plusMinutes(15));
        codeRepository.save(verificationCode);

        emailService.enviarCodigoVerificacion(user.getEmail(), code);

        return "Registro exitoso. Revisa tu correo para verificar tu cuenta.";
    }

    @Transactional
    public String verify(VerifyRequest request) {
        VerificationCode verificationCode = codeRepository.findByEmailAndCode(request.email(), request.code())
                .orElseThrow(() -> new IllegalArgumentException("Código inválido o correo incorrecto"));

        if (verificationCode.getUsed() || verificationCode.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("El código ha expirado o ya fue usado");
        }

        verificationCode.setUsed(true);
        codeRepository.save(verificationCode);

        User user = userRepository.findByEmail(request.email()).orElseThrow();
        user.setIsActive(true);
        userRepository.save(user);

        emailService.enviarCorreoBienvenida(user.getEmail(), user.getUserName());

        return "Cuenta verificada exitosamente.";
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        User user = userRepository.findByEmail(request.email()).orElseThrow();

        boolean hasVerified = codeRepository.existsByEmailAndUsedTrue(request.email());
        if (!hasVerified) {
            throw new IllegalArgumentException("La cuenta no ha sido verificada. Revisa tu correo.");
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(userDetails);

        return new AuthResponse(token, user.getUserName(), user.getRole().getName());
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        VerificationCode resetToken = codeRepository.findByCode(token)
                .orElseThrow(() -> new IllegalArgumentException("Enlace inválido o no encontrado en la base de datos."));

        if (resetToken.getUsed() || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("El enlace ha expirado o ya fue utilizado.");
        }

        User user = userRepository.findByEmail(resetToken.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        codeRepository.save(resetToken);
    }
}