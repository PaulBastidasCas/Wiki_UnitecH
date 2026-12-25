package com.wiki.wiki_unitec.security;

import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.repositories.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AppUserPrincipal loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByLogin(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        String role = user.getRole().getName().toUpperCase(Locale.ROOT);
        return new AppUserPrincipal(
                user.getEmail(),
                user.getPassword(),
                Boolean.TRUE.equals(user.getIsActive()),
                user.getTokenVersion(),
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
