package com.gurukul.common.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/**
 * The authenticated identity every service carries through a request.
 *
 * <p>Unlike the monolith's version of this class, this is built entirely
 * from a validated JWT's claims (see {@link JwtValidationFilter}) — there
 * is no constructor that takes a {@code User} entity, because outside
 * identity-service no such entity exists to build one from. This is the
 * whole point of the split: every other service authenticates a request
 * with zero database calls, trusting whatever identity-service asserted
 * into the token at issue time.
 *
 * <p>One real consequence of this: disabling/suspending a user no longer
 * takes effect on their very next request (as it did when this was
 * rebuilt from a live DB row every time) — it takes effect once their
 * current access token expires (<= 15 minutes) or their refresh token is
 * revoked and they're forced to re-authenticate. This is the standard
 * revocation tradeoff of stateless JWTs; the short access-token TTL is
 * what keeps the blast radius small.
 */
@Getter
public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String fullName;
    private final UUID institutionId;
    private final Set<GrantedAuthority> authorities;

    public UserPrincipal(UUID id, String email, String fullName, UUID institutionId, Set<GrantedAuthority> authorities) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.institutionId = institutionId;
        this.authorities = authorities;
    }

    public boolean hasRole(String role) {
        return authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    /** No password hash is ever on the token — this identity was already authenticated by identity-service. */
    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return email;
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

    /** No live status to check outside identity-service — see the class Javadoc's revocation-tradeoff note. */
    @Override
    public boolean isEnabled() {
        return true;
    }
}
