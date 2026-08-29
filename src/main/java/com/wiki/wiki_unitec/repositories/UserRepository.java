package com.wiki.wiki_unitec.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.User;

public interface UserRepository extends JpaRepository<User, Integer>{

    Optional<User> findByEmail(String email);
}
