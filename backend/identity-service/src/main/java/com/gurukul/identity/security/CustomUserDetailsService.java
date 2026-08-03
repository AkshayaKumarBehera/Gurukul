package com.gurukul.identity.security;

import com.gurukul.identity.iam.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Used only by the {@code POST /auth/login} flow's {@code AuthenticationManager}
 * — this is the one place in the whole system that still needs to load a
 * full {@code User} row by email to check a password. Every other
 * authenticated request across every service uses the stateless
 * {@code JwtValidationFilter} instead.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {
        return userRepository.findByEmailAndDeletedAtIsNull(email)
                .map(LoginUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("No account for email: " + email));
    }
}
