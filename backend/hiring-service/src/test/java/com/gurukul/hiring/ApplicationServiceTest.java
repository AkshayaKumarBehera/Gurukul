package com.gurukul.hiring;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ConflictException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.ApplyRequest;
import com.gurukul.hiring.entity.*;
import com.gurukul.hiring.repository.ApplicationRepository;
import com.gurukul.hiring.repository.ApplicationStageHistoryRepository;
import com.gurukul.hiring.service.ApplicationService;
import com.gurukul.hiring.service.HiringEventPublisher;
import com.gurukul.hiring.service.RequisitionService;
import com.gurukul.hiring.service.client.TalentServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock private ApplicationRepository applicationRepository;
    @Mock private ApplicationStageHistoryRepository historyRepository;
    @Mock private RequisitionService requisitionService;
    @Mock private TalentServiceClient talentServiceClient;
    @Mock private HiringEventPublisher eventPublisher;

    @InjectMocks
    private ApplicationService applicationService;

    private UUID candidateUserId;
    private UUID requisitionId;
    private Requisition requisition;
    private UserPrincipal candidate;
    private TalentServiceClient.CandidateProfileSummary candidateProfile;

    @BeforeEach
    void setUp() {
        candidateUserId = UUID.randomUUID();
        requisitionId = UUID.randomUUID();

        candidate = new UserPrincipal(candidateUserId, "arjun@example.com", "Arjun Mehta", null, Set.of());

        candidateProfile = new TalentServiceClient.CandidateProfileSummary(
                UUID.randomUUID(), candidateUserId, "Arjun Mehta");

        JobTitle jobTitle = JobTitle.builder().roleCategory(RoleCategory.TEACHING).name("Assistant Professor").build();
        requisition = Requisition.builder()
                .id(requisitionId)
                .institutionId(UUID.randomUUID())
                .institutionName("Konkan Institute of Engineering")
                .institutionType("ENGINEERING_COLLEGE")
                .institutionVerificationStatus("VERIFIED")
                .jobTitle(jobTitle)
                .status(RequisitionStatus.PUBLISHED)
                .build();
    }

    @Test
    void apply_succeedsForAPublishedRequisitionWithNoActiveApplication() {
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);
        when(talentServiceClient.getOrCreateCandidateProfile(candidateUserId, candidate.getFullName(), candidate.getEmail()))
                .thenReturn(candidateProfile);
        when(applicationRepository.existsByRequisitionIdAndCandidateProfileIdAndStatusNotInAndDeletedAtIsNull(
                eq(requisitionId), eq(candidateProfile.id()), any())).thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });

        var response = applicationService.apply(candidate, requisitionId, new ApplyRequest("Great fit"));

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED.name());
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void apply_rejectsASecondActiveApplicationToTheSameRequisition() {
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);
        when(talentServiceClient.getOrCreateCandidateProfile(candidateUserId, candidate.getFullName(), candidate.getEmail()))
                .thenReturn(candidateProfile);
        when(applicationRepository.existsByRequisitionIdAndCandidateProfileIdAndStatusNotInAndDeletedAtIsNull(
                eq(requisitionId), eq(candidateProfile.id()), any())).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(candidate, requisitionId, new ApplyRequest(null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already have an active application");

        verify(applicationRepository, never()).save(any());
    }

    @Test
    void apply_rejectsApplyingToARequisitionThatIsNotPublished() {
        requisition.setStatus(RequisitionStatus.DRAFT);
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);

        assertThatThrownBy(() -> applicationService.apply(candidate, requisitionId, new ApplyRequest(null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not open for applications");

        verifyNoInteractions(applicationRepository);
        verifyNoInteractions(talentServiceClient);
    }

    @Test
    void apply_allowsReapplicationAfterAPriorRejection() {
        // The repository query itself excludes REJECTED/WITHDRAWN — this test documents
        // that BR-02's exclusion set is exactly {REJECTED, WITHDRAWN}, matching the
        // partial unique index in V1__init.sql.
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);
        when(talentServiceClient.getOrCreateCandidateProfile(candidateUserId, candidate.getFullName(), candidate.getEmail()))
                .thenReturn(candidateProfile);
        when(applicationRepository.existsByRequisitionIdAndCandidateProfileIdAndStatusNotInAndDeletedAtIsNull(
                eq(requisitionId), eq(candidateProfile.id()),
                eq(EnumSet.of(ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN))))
                .thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = applicationService.apply(candidate, requisitionId, new ApplyRequest(null));

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED.name());
    }
}
