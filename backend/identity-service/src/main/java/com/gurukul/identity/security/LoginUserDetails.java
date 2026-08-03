package com.gurukul.identity.security;

import com.gurukul.identity.iam.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * Deliberately separate from the shared {@code UserPrincipal} (gurukul-common):
 * {@code DaoAuthenticationProvider} needs {@link #getPassword()} to verify
 * credentials during {@code POST /auth/login}, but {@code UserPrincipal} —
 * built from JWT claims everywhere else in the system — never carries a
 * password hash and never should. This class exists only to satisfy
 * {@code UserDetailsService} for that one login check; {@code AuthService}
 * re-fetches the real {@code User} row by email after authentication
 * succeeds and builds the actual {@code UserPrincipal} from that via
 * {@link UserPrincipalFactory}.
 */
class LoginUserDetails implements UserDetails {

    private final User user;

    LoginUserDetails(User user) {
        this.user = user;
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return user.getRoles().stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isEnabled() {
        return user.getStatus() == User.UserStatus.ACTIVE;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
}
