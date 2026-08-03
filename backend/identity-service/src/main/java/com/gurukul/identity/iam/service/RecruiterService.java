package com.gurukul.identity.iam.service;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ConflictException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.identity.iam.dto.CreateRecruiterRequest;
import com.gurukul.identity.iam.dto.CreateRecruiterResponse;
import com.gurukul.identity.iam.dto.UserResponse;
import com.gurukul.identity.iam.entity.Role;
import com.gurukul.identity.iam.entity.User;
import com.gurukul.identity.iam.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;

/**
 * RECRUITER accounts are never self-signup (see AuthService.SELF_SIGNUP_ROLES)
 * — an institution admin provisions them directly here and relays the
 * returned temp password out of band, since comms-service (which would email
 * it) doesn't exist yet.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class RecruiterService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CreateRecruiterResponse createRecruiter(UserPrincipal caller, CreateRecruiterRequest request) {
        if (caller.getInstitutionId() == null) {
            throw new BadRequestException(
                    "Your institution isn't linked to your account yet — call /auth/refresh and try again");
        }
        if (userRepository.existsByEmailAndDeletedAtIsNull(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }

        String temporaryPassword = generateTemporaryPassword();
        User user = User.builder()
                .email(request.email())
                .fullName(request.fullName())
                .passwordHash(passwordEncoder.encode(temporaryPassword))
                .roles(Set.of(Role.RECRUITER))
                .institutionId(caller.getInstitutionId())
                .build();
        userRepository.save(user);

        return new CreateRecruiterResponse(UserResponse.from(user), temporaryPassword);
    }

    private static String generateTemporaryPassword() {
        byte[] bytes = new byte[12];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
