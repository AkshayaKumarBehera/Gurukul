package com.gurukul.api.iam;

import com.gurukul.api.common.exception.BadRequestException;
import com.gurukul.api.common.exception.ConflictException;
import com.gurukul.api.core.entity.Institution;
import com.gurukul.api.core.entity.InstitutionType;
import com.gurukul.api.core.repository.InstitutionRepository;
import com.gurukul.api.iam.dto.AuthResponse;
import com.gurukul.api.iam.dto.SignupRequest;
import com.gurukul.api.iam.entity.Role;
import com.gurukul.api.iam.entity.User;
import com.gurukul.api.iam.repository.UserRepository;
import com.gurukul.api.iam.service.AuthService;
import com.gurukul.api.security.jwt.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private InstitutionRepository institutionRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private SignupRequest candidateSignup;

    @BeforeEach
    void setUp() {
        candidateSignup = new SignupRequest("Arjun Mehta", "arjun@example.com", "password123", Role.CANDIDATE, null, null);
    }

    @Test
    void signup_createsAccountAndIssuesTokens() {
        when(userRepository.existsByEmailAndDeletedAtIsNull(candidateSignup.email())).thenReturn(false);
        when(passwordEncoder.encode(candidateSignup.password())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");
        when(jwtService.issueRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = authService.signup(candidateSignup);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.user().email()).isEqualTo("arjun@example.com");
        assertThat(response.user().roles()).containsExactly("CANDIDATE");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void signup_rejectsDuplicateEmail() {
        when(userRepository.existsByEmailAndDeletedAtIsNull(candidateSignup.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(candidateSignup))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any());
    }

    @Test
    void signup_rejectsSelfAssignedPlatformOpsRole() {
        SignupRequest opsAttempt = new SignupRequest("Sneaky Ops", "sneaky@example.com", "password123", Role.PLATFORM_OPS, null, null);

        assertThatThrownBy(() -> authService.signup(opsAttempt))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot self-register");

        verifyNoInteractions(userRepository);
    }

    @Test
    void signup_institutionAdminAutoCreatesAndLinksInstitution() {
        SignupRequest adminSignup = new SignupRequest("Meera Kulkarni", "meera@konkan.edu.in", "password123",
                Role.INSTITUTION_ADMIN, "Konkan Institute of Engineering", InstitutionType.ENGINEERING_COLLEGE);

        when(userRepository.existsByEmailAndDeletedAtIsNull(adminSignup.email())).thenReturn(false);
        when(passwordEncoder.encode(adminSignup.password())).thenReturn("hashed");
        when(institutionRepository.save(any(Institution.class))).thenAnswer(inv -> {
            Institution institution = inv.getArgument(0);
            institution.setId(java.util.UUID.randomUUID());
            return institution;
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");
        when(jwtService.issueRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = authService.signup(adminSignup);

        assertThat(response.user().institutionId()).isNotNull();
        verify(institutionRepository).save(any(Institution.class));
    }

    @Test
    void signup_institutionAdminWithoutInstitutionNameIsRejected() {
        SignupRequest adminSignup = new SignupRequest("Meera Kulkarni", "meera@konkan.edu.in", "password123",
                Role.INSTITUTION_ADMIN, null, InstitutionType.ENGINEERING_COLLEGE);

        when(userRepository.existsByEmailAndDeletedAtIsNull(adminSignup.email())).thenReturn(false);

        assertThatThrownBy(() -> authService.signup(adminSignup))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Institution name is required");

        verifyNoInteractions(institutionRepository);
        verify(userRepository, never()).save(any());
    }
}
