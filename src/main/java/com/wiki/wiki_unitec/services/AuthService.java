package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.exceptions.ResourceNotFoundException;
import com.wiki.wiki_unitec.models.PasswordResetToken;
import com.wiki.wiki_unitec.models.Rol;
import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.models.VerificationCode;
import com.wiki.wiki_unitec.models.dtos.auth.AuthResponse;
import com.wiki.wiki_unitec.models.dtos.auth.LoginRequest;
import com.wiki.wiki_unitec.models.dtos.auth.RegisterRequest;
import com.wiki.wiki_unitec.models.dtos.auth.ResetPasswordRequest;
import com.wiki.wiki_unitec.models.dtos.auth.VerifyRequest;
import com.wiki.wiki_unitec.repositories.PasswordResetTokenRepository;
import com.wiki.wiki_unitec.repositories.RolRepository;
import com.wiki.wiki_unitec.repositories.UserRepository;
import com.wiki.wiki_unitec.repositories.VerificationCodeRepository;
import com.wiki.wiki_unitec.security.AppUserPrincipal;
import com.wiki.wiki_unitec.security.JwtService;
import com.wiki.wiki_unitec.security.SecureTokens;
import com.wiki.wiki_unitec.validation.Usernames;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    private static final int CODE_MINUTES = 15;
    private static final int RESET_MINUTES = 60;
    private static final int MAX_CODE_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final RolRepository rolRepository;
    private final VerificationCodeRepository codeRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ApplicationEventPublisher events;

    public AuthService(UserRepository userRepository, RolRepository rolRepository,
                       VerificationCodeRepository codeRepository, PasswordResetTokenRepository resetTokenRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuthenticationManager authenticationManager, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.rolRepository = rolRepository;
        this.codeRepository = codeRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.events = events;
    }

    @Transactional
    public String register(RegisterRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        String username = Usernames.check(request.username());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("El email ya está registrado");
        }
        if (userRepository.existsByUserName(username)) {
            throw new BadRequestException("Ese nombre de usuario ya está en uso");
        }
        Rol role = rolRepository.findByName("USER")
                .orElseThrow(() -> new IllegalStateException("Falta el rol USER en la base de datos"));

        User user = new User();
        user.setUserName(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        userRepository.save(user);

        issueCode(user);
        return "Registro exitoso. Revisa tu correo para verificar tu cuenta.";
    }

    /** Siempre responde lo mismo, para no revelar qué correos tienen cuenta. */
    @Transactional
    public String resendVerification(String email) {
        userRepository.findByLogin(email)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(this::issueCode);
        return "Si la cuenta existe y falta verificarla, te enviamos un código nuevo.";
    }

    // Sin noRollbackFor, la excepción desharía también el contador de intentos.
    @Transactional(noRollbackFor = BadRequestException.class)
    public String verify(VerifyRequest request) {
        User user = userRepository.findByLogin(request.email()).orElseThrow(AuthService::invalidCode);
        VerificationCode code = codeRepository.findFirstByEmailAndUsedFalseOrderByIdDesc(user.getEmail())
                .orElseThrow(AuthService::invalidCode);

        if (code.getExpiresAt().isBefore(LocalDateTime.now()) || code.getAttempts() >= MAX_CODE_ATTEMPTS) {
            throw new BadRequestException("El código ha expirado o ya no es válido. Solicita uno nuevo.");
        }
        if (!code.getCode().equals(request.code())) {
            code.setAttempts(code.getAttempts() + 1);
            throw invalidCode();
        }

        code.setUsed(true);
        // No toca isActive: verificar el correo no debe reactivar una cuenta desactivada.
        user.setEmailVerified(true);
        events.publishEvent(new AuthEvents.AccountVerified(user.getEmail(), user.getUserName()));
        return "Cuenta verificada exitosamente.";
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();

        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        if (!user.isEmailVerified()) {
            throw new BadRequestException("La cuenta no ha sido verificada. Revisa tu correo.");
        }
        return new AuthResponse(jwtService.generateToken(principal), user.getUserName(), user.getRole().getName());
    }

    /** Cierra la sesión en todos los dispositivos. */
    @Transactional
    public void logout(String email) {
        userRepository.findByEmail(email).ifPresent(User::revokeTokens);
    }

    /** No informa si el correo existe. */
    @Transactional
    public void requestPasswordReset(String email) {
        userRepository.findByLogin(email)
                .filter(user -> Boolean.TRUE.equals(user.getIsActive()))
                .ifPresent(user -> {
                    String token = SecureTokens.urlToken();
                    resetTokenRepository.deleteByUserId(user.getId());
                    resetTokenRepository.save(new PasswordResetToken(user, SecureTokens.sha256(token),
                            LocalDateTime.now().plusMinutes(RESET_MINUTES)));
                    events.publishEvent(new AuthEvents.PasswordResetRequested(user.getEmail(), token));
                });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = resetTokenRepository.findByTokenHash(SecureTokens.sha256(request.token().strip()))
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new BadRequestException("El enlace no es válido, ha expirado o ya fue utilizado."));

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.revokeTokens();
        // Recibir el enlace demuestra que el correo es suyo.
        user.setEmailVerified(true);
        resetTokenRepository.delete(token);
    }

    private void issueCode(User user) {
        codeRepository.deletePending(user.getEmail());

        VerificationCode code = new VerificationCode();
        code.setEmail(user.getEmail());
        code.setCode(SecureTokens.sixDigitCode());
        code.setExpiresAt(LocalDateTime.now().plusMinutes(CODE_MINUTES));
        codeRepository.save(code);

        events.publishEvent(new AuthEvents.VerificationCodeIssued(user.getEmail(), code.getCode()));
    }

    private static BadRequestException invalidCode() {
        return new BadRequestException("Código inválido o correo incorrecto");
    }
}
