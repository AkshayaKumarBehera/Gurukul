package com.gurukul.api.hiring;

import com.gurukul.api.common.exception.BadRequestException;
import com.gurukul.api.common.exception.ConflictException;
import com.gurukul.api.hiring.dto.ApplyRequest;
import com.gurukul.api.hiring.entity.*;
import com.gurukul.api.hiring.repository.ApplicationRepository;
import com.gurukul.api.hiring.repository.ApplicationStageHistoryRepository;
import com.gurukul.api.hiring.service.ApplicationService;
import com.gurukul.api.hiring.service.HiringEventPublisher;
import com.gurukul.api.hiring.service.RequisitionService;
import com.gurukul.api.talent.entity.CandidateProfile;
import com.gurukul.api.talent.service.CandidateProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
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
    @Mock private CandidateProfileService candidateProfileService;
    @Mock private HiringEventPublisher eventPublisher;

    @InjectMocks
    private ApplicationService applicationService;

    private UUID candidateUserId;
    private UUID requisitionId;
    private Requisition requisition;
    private CandidateProfile candidateProfile;

    @BeforeEach
    void setUp() {
        candidateUserId = UUID.randomUUID();
        requisitionId = UUID.randomUUID();

        candidateProfile = CandidateProfile.builder()
                .id(UUID.randomUUID())
                .userId(candidateUserId)
                .fullName("Arjun Mehta")
                .email("arjun@example.com")
                .build();

        JobTitle jobTitle = JobTitle.builder().roleCategory(RoleCategory.TEACHING).name("Assistant Professor").build();
        var institution = com.gurukul.api.core.entity.Institution.builder()
                .id(UUID.randomUUID())
                .displayName("Konkan Institute of Engineering")
                .build();
        requisition = Requisition.builder()
                .id(requisitionId)
                .institution(institution)
                .jobTitle(jobTitle)
                .status(RequisitionStatus.PUBLISHED)
                .build();
    }

    @Test
    void apply_succeedsForAPublishedRequisitionWithNoActiveApplication() {
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);
        when(candidateProfileService.findEntityByUserId(candidateUserId)).thenReturn(candidateProfile);
        when(applicationRepository.existsByRequisitionIdAndCandidateIdAndStatusNotInAndDeletedAtIsNull(
                eq(requisitionId), eq(candidateProfile.getId()), any())).thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });

        var response = applicationService.apply(candidateUserId, requisitionId, new ApplyRequest("Great fit"));

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED.name());
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void apply_rejectsASecondActiveApplicationToTheSameRequisition() {
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);
        when(candidateProfileService.findEntityByUserId(candidateUserId)).thenReturn(candidateProfile);
        when(applicationRepository.existsByRequisitionIdAndCandidateIdAndStatusNotInAndDeletedAtIsNull(
                eq(requisitionId), eq(candidateProfile.getId()), any())).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(candidateUserId, requisitionId, new ApplyRequest(null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already have an active application");

        verify(applicationRepository, never()).save(any());
    }

    @Test
    void apply_rejectsApplyingToARequisitionThatIsNotPublished() {
        requisition.setStatus(RequisitionStatus.DRAFT);
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);

        assertThatThrownBy(() -> applicationService.apply(candidateUserId, requisitionId, new ApplyRequest(null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not open for applications");

        verifyNoInteractions(applicationRepository);
    }

    @Test
    void apply_allowsReapplicationAfterAPriorRejection() {
        // The repository query itself excludes REJECTED/WITHDRAWN — this test documents
        // that BR-02's exclusion set is exactly {REJECTED, WITHDRAWN}, matching the
        // partial unique index in V1__init.sql.
        when(requisitionService.findEntity(requisitionId)).thenReturn(requisition);
        when(candidateProfileService.findEntityByUserId(candidateUserId)).thenReturn(candidateProfile);
        when(applicationRepository.existsByRequisitionIdAndCandidateIdAndStatusNotInAndDeletedAtIsNull(
                eq(requisitionId), eq(candidateProfile.getId()),
                eq(EnumSet.of(ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN))))
                .thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = applicationService.apply(candidateUserId, requisitionId, new ApplyRequest(null));

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED.name());
    }
}
