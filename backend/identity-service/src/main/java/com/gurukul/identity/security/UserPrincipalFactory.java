package com.gurukul.identity.security;

import com.gurukul.common.security.UserPrincipal;
import com.gurukul.identity.iam.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link UserPrincipal} lives in gurukul-common and has no constructor
 * that takes a {@code User} entity — common can't depend on any service's
 * entity types. identity-service is the only place that ever has a real
 * {@code User} row, so this is the one place that builds a
 * {@code UserPrincipal} from one, via the shared class's public
 * claims-shaped constructor.
 */
public final class UserPrincipalFactory {

    private UserPrincipalFactory() {
    }

    public static UserPrincipal from(User user) {
        Set<GrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toSet());
        return new UserPrincipal(user.getId(), user.getEmail(), user.getFullName(), user.getInstitutionId(), authorities);
    }
}
