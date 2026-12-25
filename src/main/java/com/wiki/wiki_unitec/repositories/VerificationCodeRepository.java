package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.VerificationCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Integer> {

    /** Bloquea la fila: varios intentos simultáneos no pueden saltarse el contador. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VerificationCode> findFirstByEmailAndUsedFalseOrderByIdDesc(String email);

    @Modifying
    @Query("delete from VerificationCode v where v.email = :email and v.used = false")
    void deletePending(@Param("email") String email);

    @Modifying
    @Query("delete from VerificationCode v where v.used = false and v.expiresAt < :now")
    int deleteExpired(@Param("now") LocalDateTime now);
}
