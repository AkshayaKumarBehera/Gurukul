package com.gurukul.talent.service;

import com.gurukul.common.security.UserPrincipal;
import com.gurukul.talent.dto.CandidateProfileSummaryResponse;
import com.gurukul.talent.dto.ProfileResponse;
import com.gurukul.talent.entity.CandidateProfile;
import com.gurukul.talent.repository.CandidateProfileRepository;
import com.gurukul.talent.repository.CredentialRepository;
import com.gurukul.talent.repository.EducationRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateProfileServiceTest {

    @Mock private CandidateProfileRepository candidateProfileRepository;
    @Mock private EducationRecordRepository educationRecordRepository;
    @Mock private CredentialRepository credentialRepository;

    @InjectMocks
    private CandidateProfileService candidateProfileService;

    @Test
    void getMyProfile_autoCreatesProfileFromPrincipalWhenNoneExists() {
        UUID userId = UUID.randomUUID();
        Set<GrantedAuthority> authorities = Set.of(new SimpleGrantedAuthority("ROLE_CANDIDATE"));
        UserPrincipal principal = new UserPrincipal(userId, "arjun@example.com", "Arjun Mehta", null, authorities);

        when(candidateProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(candidateProfileRepository.save(any(CandidateProfile.class))).thenAnswer(inv -> {
            CandidateProfile saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        when(educationRecordRepository.findAllByCandidateId(any())).thenReturn(List.of());
        when(credentialRepository.findAllByCandidateId(any())).thenReturn(List.of());

        ProfileResponse response = candidateProfileService.getMyProfile(principal);

        assertThat(response.fullName()).isEqualTo("Arjun Mehta");
        assertThat(response.email()).isEqualTo("arjun@example.com");
        verify(candidateProfileRepository).save(argThat(p ->
                p.getUserId().equals(userId)
                        && p.getFullName().equals("Arjun Mehta")
                        && p.getEmail().equals("arjun@example.com")));
    }

    @Test
    void getOrCreateForInternalCall_createsOnceThenReturnsExistingWithoutDuplicating() {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();

        // First call: no existing profile, so it's created from the asserted params.
        when(candidateProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(candidateProfileRepository.save(any(CandidateProfile.class))).thenAnswer(inv -> {
            CandidateProfile saved = inv.getArgument(0);
            saved.setId(profileId);
            return saved;
        });

        CandidateProfileSummaryResponse first =
                candidateProfileService.getOrCreateForInternalCall(userId, "Priya Nair", "priya@example.com");

        assertThat(first.id()).isEqualTo(profileId);
        assertThat(first.userId()).isEqualTo(userId);
        assertThat(first.fullName()).isEqualTo("Priya Nair");
        verify(candidateProfileRepository, times(1)).save(any(CandidateProfile.class));

        // Second call: repository now reports the profile exists, so no second save happens.
        CandidateProfile existing = CandidateProfile.builder()
                .userId(userId).fullName("Priya Nair").email("priya@example.com").build();
        existing.setId(profileId);
        when(candidateProfileRepository.findByUserId(userId)).thenReturn(Optional.of(existing));

        CandidateProfileSummaryResponse second =
                candidateProfileService.getOrCreateForInternalCall(userId, "Priya Nair", "priya@example.com");

        assertThat(second.id()).isEqualTo(profileId);
        verify(candidateProfileRepository, times(1)).save(any(CandidateProfile.class));
    }
}
