package com.wiki.wiki_unitec.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.JwtToken;

public interface JwtTokenRepository extends JpaRepository<JwtToken, Integer>{

}
