package com.wiki.wiki_unitec.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.User;

public interface UserRepository extends JpaRepository<User, Integer>{

}
