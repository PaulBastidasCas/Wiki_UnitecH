package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUserName(String userName);

    @EntityGraph(attributePaths = "role")
    List<User> findByIsActiveTrueOrderById();

    @EntityGraph(attributePaths = "role")
    List<User> findAllByOrderById();

    /** Las cuentas nuevas guardan el correo en minúsculas; las antiguas, como se escribió. */
    default Optional<User> findByLogin(String email) {
        String exact = email.strip();
        return findByEmail(exact).or(() -> findByEmail(exact.toLowerCase(Locale.ROOT)));
    }
}
