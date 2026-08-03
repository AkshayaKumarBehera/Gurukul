package com.gurukul.hiring;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.RequisitionRequest;
import com.gurukul.hiring.entity.EligibilityBody;
import com.gurukul.hiring.entity.EngagementType;
import com.gurukul.hiring.entity.JobTitle;
import com.gurukul.hiring.entity.Requisition;
import com.gurukul.hiring.entity.RequisitionStatus;
import com.gurukul.hiring.entity.RoleCategory;
import com.gurukul.hiring.repository.JobTitleRepository;
import com.gurukul.hiring.repository.RequisitionRepository;
import com.gurukul.hiring.repository.RequisitionStatusHistoryRepository;
import com.gurukul.hiring.service.HiringEventPublisher;
import com.gurukul.hiring.service.RequisitionService;
import com.gurukul.hiring.service.client.CoreServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RequisitionServiceTest {

    @Mock private RequisitionRepository requisitionRepository;
    @Mock private RequisitionStatusHistoryRepository historyRepository;
    @Mock private JobTitleRepository jobTitleRepository;
    @Mock private CoreServiceClient coreServiceClient;
    @Mock private HiringEventPublisher eventPublisher;

    @InjectMocks
    private RequisitionService requisitionService;

    private UUID institutionId;
    private UUID campusId;
    private UUID jobTitleId;
    private JobTitle jobTitle;
    private CoreServiceClient.InstitutionSummary institutionSummary;
    private CoreServiceClient.CampusSummary campusSummary;

    private static UserPrincipal principal(UUID institutionId, String... roles) {
        Set<GrantedAuthority> authorities = new java.util.HashSet<>();
        for (String role : roles) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        return new UserPrincipal(UUID.randomUUID(), "admin@example.com", "Admin User", institutionId, authorities);
    }

    @BeforeEach
    void setUp() {
        institutionId = UUID.randomUUID();
        campusId = UUID.randomUUID();
        jobTitleId = UUID.randomUUID();

        jobTitle = JobTitle.builder()
                .id(jobTitleId)
                .roleCategory(RoleCategory.TEACHING)
                .name("Assistant Professor")
                .build();

        institutionSummary = new CoreServiceClient.InstitutionSummary(
                institutionId, "Konkan Institute of Engineering", "ENGINEERING_COLLEGE", "VERIFIED");
        campusSummary = new CoreServiceClient.CampusSummary(campusId, "Pune", "Maharashtra");
    }

    @Test
    void create_succeedsAndDenormalizesInstitutionAndCampusFieldsOntoTheSavedRequisition() {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");
        RequisitionRequest request = new RequisitionRequest(
                campusId, jobTitleId, EngagementType.PERMANENT, "Computer Science",
                EligibilityBody.AICTE, "M.Tech", "Great role", 2);

        when(jobTitleRepository.findById(jobTitleId)).thenReturn(java.util.Optional.of(jobTitle));
        when(coreServiceClient.getInstitution(institutionId)).thenReturn(institutionSummary);
        when(coreServiceClient.getCampus(campusId)).thenReturn(campusSummary);
        when(requisitionRepository.save(any(Requisition.class))).thenAnswer(inv -> {
            Requisition r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        var response = requisitionService.create(institutionId, caller, request);

        assertThat(response.institutionId()).isEqualTo(institutionId);
        assertThat(response.institutionName()).isEqualTo("Konkan Institute of Engineering");
        assertThat(response.institutionType()).isEqualTo("ENGINEERING_COLLEGE");
        assertThat(response.institutionVerificationStatus()).isEqualTo("VERIFIED");
        assertThat(response.campusCity()).isEqualTo("Pune");
        assertThat(response.campusState()).isEqualTo("Maharashtra");

        verify(coreServiceClient).getInstitution(institutionId);
        verify(coreServiceClient).getCampus(campusId);
        verify(requisitionRepository).save(any(Requisition.class));
    }

    @Test
    void create_neverCallsCampusLookupWhenNoCampusIdIsProvided() {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");
        RequisitionRequest request = new RequisitionRequest(
                null, jobTitleId, EngagementType.PERMANENT, "Computer Science",
                EligibilityBody.AICTE, "M.Tech", "Great role", 2);

        when(jobTitleRepository.findById(jobTitleId)).thenReturn(java.util.Optional.of(jobTitle));
        when(coreServiceClient.getInstitution(institutionId)).thenReturn(institutionSummary);
        when(requisitionRepository.save(any(Requisition.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = requisitionService.create(institutionId, caller, request);

        assertThat(response.campusCity()).isNull();
        assertThat(response.campusState()).isNull();
        verify(coreServiceClient, never()).getCampus(any());
    }

    @Test
    void create_rejectsACallerFromADifferentInstitution() {
        UserPrincipal caller = principal(UUID.randomUUID(), "INSTITUTION_ADMIN");
        RequisitionRequest request = new RequisitionRequest(
                null, jobTitleId, EngagementType.PERMANENT, null, null, null, null, 1);

        assertThatThrownBy(() -> requisitionService.create(institutionId, caller, request))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(coreServiceClient);
        verifyNoInteractions(requisitionRepository);
    }

    @Test
    void create_allowsPlatformOpsToActOnAnyInstitution() {
        UserPrincipal platformOps = principal(UUID.randomUUID(), "PLATFORM_OPS");
        RequisitionRequest request = new RequisitionRequest(
                null, jobTitleId, EngagementType.PERMANENT, null, null, null, null, 1);

        when(jobTitleRepository.findById(jobTitleId)).thenReturn(java.util.Optional.of(jobTitle));
        when(coreServiceClient.getInstitution(institutionId)).thenReturn(institutionSummary);
        when(requisitionRepository.save(any(Requisition.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = requisitionService.create(institutionId, platformOps, request);

        assertThat(response.institutionId()).isEqualTo(institutionId);
    }

    @Test
    void publish_rejectsATeachingRequisitionThatDisablesMandatoryVerification() {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");
        Requisition requisition = Requisition.builder()
                .id(UUID.randomUUID())
                .institutionId(institutionId)
                .institutionName("Konkan Institute of Engineering")
                .institutionType("ENGINEERING_COLLEGE")
                .institutionVerificationStatus("VERIFIED")
                .jobTitle(jobTitle)
                .status(RequisitionStatus.DRAFT)
                .requiresVerification(false)
                .build();
        when(requisitionRepository.findByIdAndDeletedAtIsNull(requisition.getId())).thenReturn(java.util.Optional.of(requisition));

        assertThatThrownBy(() -> requisitionService.publish(requisition.getId(), caller))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("BR-04");

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void publish_rejectsACallerFromADifferentInstitution() {
        UserPrincipal caller = principal(UUID.randomUUID(), "INSTITUTION_ADMIN");
        Requisition requisition = Requisition.builder()
                .id(UUID.randomUUID())
                .institutionId(institutionId)
                .institutionName("Konkan Institute of Engineering")
                .institutionType("ENGINEERING_COLLEGE")
                .institutionVerificationStatus("VERIFIED")
                .jobTitle(jobTitle)
                .status(RequisitionStatus.DRAFT)
                .requiresVerification(true)
                .build();
        when(requisitionRepository.findByIdAndDeletedAtIsNull(requisition.getId())).thenReturn(java.util.Optional.of(requisition));

        assertThatThrownBy(() -> requisitionService.publish(requisition.getId(), caller))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void publish_allowsPlatformOpsToPublishAnyInstitutionsRequisition() {
        UserPrincipal platformOps = principal(UUID.randomUUID(), "PLATFORM_OPS");
        Requisition requisition = Requisition.builder()
                .id(UUID.randomUUID())
                .institutionId(institutionId)
                .institutionName("Konkan Institute of Engineering")
                .institutionType("ENGINEERING_COLLEGE")
                .institutionVerificationStatus("VERIFIED")
                .campusCity("Pune")
                .campusState("Maharashtra")
                .jobTitle(jobTitle)
                .engagementType(EngagementType.PERMANENT)
                .status(RequisitionStatus.DRAFT)
                .requiresVerification(true)
                .build();
        when(requisitionRepository.findByIdAndDeletedAtIsNull(requisition.getId())).thenReturn(java.util.Optional.of(requisition));
        when(requisitionRepository.save(any(Requisition.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = requisitionService.publish(requisition.getId(), platformOps);

        assertThat(response.status()).isEqualTo(RequisitionStatus.PUBLISHED.name());
        verify(eventPublisher).publishRequisitionPublished(any());
    }
}
