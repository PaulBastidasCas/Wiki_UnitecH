package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.repositories.PasswordResetTokenRepository;
import com.wiki.wiki_unitec.repositories.VerificationCodeRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Borra cada noche los códigos y enlaces vencidos. */
@Component
public class CleanupJob {

    private final VerificationCodeRepository codeRepository;
    private final PasswordResetTokenRepository resetTokenRepository;

    public CleanupJob(VerificationCodeRepository codeRepository, PasswordResetTokenRepository resetTokenRepository) {
        this.codeRepository = codeRepository;
        this.resetTokenRepository = resetTokenRepository;
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void deleteExpired() {
        LocalDateTime now = LocalDateTime.now();
        codeRepository.deleteExpired(now);
        resetTokenRepository.deleteExpired(now);
    }
}
