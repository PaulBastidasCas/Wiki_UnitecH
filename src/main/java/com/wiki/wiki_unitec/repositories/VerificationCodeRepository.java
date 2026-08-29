package com.wiki.wiki_unitec.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.VerificationCode;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Integer>{
    Optional<VerificationCode> findByEmailAndCode(String email, String code);
    boolean existsByEmailAndUsedTrue(String email);
}
