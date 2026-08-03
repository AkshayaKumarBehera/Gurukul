package com.gurukul.api.iam.service;

import com.gurukul.api.common.exception.BadRequestException;
import com.gurukul.api.common.exception.ConflictException;
import com.gurukul.api.common.exception.UnauthorizedException;
import com.gurukul.api.core.entity.Institution;
import com.gurukul.api.core.repository.InstitutionRepository;
import com.gurukul.api.iam.dto.AuthResponse;
import com.gurukul.api.iam.dto.LoginRequest;
import com.gurukul.api.iam.dto.RefreshRequest;
import com.gurukul.api.iam.dto.SignupRequest;
import com.gurukul.api.iam.dto.UserResponse;
import com.gurukul.api.iam.entity.Role;
import com.gurukul.api.iam.entity.User;
import com.gurukul.api.iam.repository.UserRepository;
import com.gurukul.api.security.UserPrincipal;
import com.gurukul.api.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    /** Roles the public signup form may self-assign. PLATFORM_OPS is deliberately excluded —
     *  an ops account is provisioned out-of-band, never through open signup. */
    private static final Set<Role> SELF_SIGNUP_ROLES = Set.of(Role.CANDIDATE, Role.INSTITUTION_ADMIN);

    private final UserRepository userRepository;
    private final InstitutionRepository institutionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthResponse signup(SignupRequest request) {
        if (!SELF_SIGNUP_ROLES.contains(request.role())) {
            throw new BadRequestException("Role " + request.role() + " cannot self-register");
        }
        if (userRepository.existsByEmailAndDeletedAtIsNull(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }

        UUID institutionId = null;
        if (request.role() == Role.INSTITUTION_ADMIN) {
            institutionId = createInstitutionForNewAdmin(request);
        }

        User user = User.builder()
                .email(request.email())
                .fullName(request.fullName())
                .passwordHash(passwordEncoder.encode(request.password()))
                .roles(Set.of(request.role()))
                .institutionId(institutionId)
                .build();
        userRepository.save(user);
        log.info("New signup: userId={} role={} institutionId={}", user.getId(), request.role(), institutionId);

        return issueTokens(user);
    }

    /**
     * There's no "join an existing institution" flow yet (that would need an
     * invite/approval mechanism this pass doesn't build), so every
     * INSTITUTION_ADMIN signup starts a brand-new institution and is linked
     * to it. KYC starts PENDING per BR-01 — nothing here marks it verified.
     */
    private UUID createInstitutionForNewAdmin(SignupRequest request) {
        if (request.institutionName() == null || request.institutionName().isBlank()) {
            throw new BadRequestException("Institution name is required for an institution account");
        }
        if (request.institutionType() == null) {
            throw new BadRequestException("Institution type is required for an institution account");
        }
        Institution institution = institutionRepository.save(Institution.builder()
                .legalName(request.institutionName())
                .displayName(request.institutionName())
                .institutionType(request.institutionType())
                .build());
        return institution.getId();
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        User user = userRepository.findByEmailAndDeletedAtIsNull(request.email())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return issueTokens(user);
    }

    public AuthResponse refresh(RefreshRequest request) {
        var rotated = jwtService.rotateRefreshToken(request.refreshToken())
                .orElseThrow(() -> new UnauthorizedException("Refresh token is invalid or has expired"));

        User user = userRepository.findById(rotated.userId())
                .orElseThrow(() -> new UnauthorizedException("Account no longer exists"));

        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        return new AuthResponse(accessToken, rotated.newToken(), UserResponse.from(user));
    }

    public void logout(String refreshToken) {
        jwtService.revokeRefreshToken(refreshToken);
    }

    private AuthResponse issueTokens(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.issueRefreshToken(user.getId());
        return new AuthResponse(accessToken, refreshToken, UserResponse.from(user));
    }
}
