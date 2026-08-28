package com.wiki.wiki_unitec.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.VerificationCode;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Integer>{

}
