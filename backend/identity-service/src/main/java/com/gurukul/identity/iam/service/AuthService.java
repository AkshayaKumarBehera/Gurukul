package com.gurukul.identity.iam.service;

import com.gurukul.common.event.InstitutionAdminSignupRequested;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ConflictException;
import com.gurukul.common.exception.UnauthorizedException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.identity.iam.dto.AuthResponse;
import com.gurukul.identity.iam.dto.LoginRequest;
import com.gurukul.identity.iam.dto.RefreshRequest;
import com.gurukul.identity.iam.dto.SignupRequest;
import com.gurukul.identity.iam.dto.UserResponse;
import com.gurukul.identity.iam.entity.Role;
import com.gurukul.identity.iam.entity.User;
import com.gurukul.identity.iam.event.IamEventPublisher;
import com.gurukul.identity.iam.repository.UserRepository;
import com.gurukul.identity.security.UserPrincipalFactory;
import com.gurukul.identity.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    /** Roles the public signup form may self-assign. PLATFORM_OPS is deliberately excluded —
     *  an ops account is provisioned out-of-band, never through open signup. */
    private static final Set<Role> SELF_SIGNUP_ROLES = Set.of(Role.CANDIDATE, Role.INSTITUTION_ADMIN);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final IamEventPublisher iamEventPublisher;

    public AuthResponse signup(SignupRequest request) {
        if (!SELF_SIGNUP_ROLES.contains(request.role())) {
            throw new BadRequestException("Role " + request.role() + " cannot self-register");
        }
        if (userRepository.existsByEmailAndDeletedAtIsNull(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }
        if (request.role() == Role.INSTITUTION_ADMIN) {
            validateInstitutionFields(request);
        }

        // institutionId always starts null, even for INSTITUTION_ADMIN — identity-service
        // has no database access to core-service's Institution table anymore. The link is
        // completed asynchronously; see the class Javadoc on InstitutionLinkedConsumer.
        User user = User.builder()
                .email(request.email())
                .fullName(request.fullName())
                .passwordHash(passwordEncoder.encode(request.password()))
                .roles(Set.of(request.role()))
                .build();
        userRepository.save(user);
        log.info("New signup: userId={} role={}", user.getId(), request.role());

        if (request.role() == Role.INSTITUTION_ADMIN) {
            iamEventPublisher.publishInstitutionAdminSignupRequested(new InstitutionAdminSignupRequested(
                    user.getId(), request.institutionName(), request.institutionType(), Instant.now()));
        }

        return issueTokens(user);
    }

    private void validateInstitutionFields(SignupRequest request) {
        if (request.institutionName() == null || request.institutionName().isBlank()) {
            throw new BadRequestException("Institution name is required for an institution account");
        }
        if (request.institutionType() == null) {
            throw new BadRequestException("Institution type is required for an institution account");
        }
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

        UserPrincipal principal = UserPrincipalFactory.from(user);
        String accessToken = jwtService.generateAccessToken(principal);
        return new AuthResponse(accessToken, rotated.newToken(), UserResponse.from(user));
    }

    public void logout(String refreshToken) {
        jwtService.revokeRefreshToken(refreshToken);
    }

    private AuthResponse issueTokens(User user) {
        UserPrincipal principal = UserPrincipalFactory.from(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.issueRefreshToken(user.getId());
        return new AuthResponse(accessToken, refreshToken, UserResponse.from(user));
    }
}
