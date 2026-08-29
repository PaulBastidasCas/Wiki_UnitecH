package com.wiki.wiki_unitec.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.Rol;

public interface RolRepository extends JpaRepository<Rol, Integer>{
    Optional<Rol> findByName(String name);
}
