package com.gurukul.talent.service;

import com.gurukul.common.event.DocumentUploaded;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.talent.dto.DocumentResponse;
import com.gurukul.talent.dto.MatchingProfileResponse;
import com.gurukul.talent.entity.CandidateProfile;
import com.gurukul.talent.entity.Credential;
import com.gurukul.talent.entity.Document;
import com.gurukul.talent.entity.DocumentType;
import com.gurukul.talent.entity.EducationRecord;
import com.gurukul.talent.entity.ExtractionStatus;
import com.gurukul.talent.repository.CredentialRepository;
import com.gurukul.talent.repository.DocumentRepository;
import com.gurukul.talent.repository.EducationRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock private CandidateProfileService candidateProfileService;
    @Mock private DocumentRepository documentRepository;
    @Mock private EducationRecordRepository educationRecordRepository;
    @Mock private CredentialRepository credentialRepository;
    @Mock private ObjectStorageService objectStorageService;
    @Mock private DocumentTextExtractor documentTextExtractor;
    @Mock private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private DocumentService documentService;

    private static UserPrincipal candidate(UUID userId) {
        Set<GrantedAuthority> authorities = Set.of(new SimpleGrantedAuthority("ROLE_CANDIDATE"));
        return new UserPrincipal(userId, "arjun@example.com", "Arjun Mehta", null, authorities);
    }

    @SuppressWarnings("unchecked")
    private void stubKafkaSendToSucceed() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));
    }

    @Test
    void upload_succeedsAndPublishesEventWithCorrectFields() {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        UserPrincipal principal = candidate(userId);

        CandidateProfile profile = CandidateProfile.builder()
                .userId(userId).fullName("Arjun Mehta").email("arjun@example.com").build();
        profile.setId(profileId);

        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", "hello world".getBytes());

        when(candidateProfileService.getMyProfileEntity(principal)).thenReturn(profile);
        when(documentTextExtractor.extractText(any(InputStream.class))).thenReturn("hello world");
        when(objectStorageService.upload(anyString(), any(InputStream.class), anyLong(), anyString()))
                .thenAnswer(inv -> inv.getArgument(0));
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> {
            Document saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        stubKafkaSendToSucceed();

        DocumentResponse response = documentService.upload(principal, DocumentType.RESUME, file);

        assertThat(response.documentType()).isEqualTo("RESUME");
        assertThat(response.originalFilename()).isEqualTo("resume.pdf");
        assertThat(response.extractionStatus()).isEqualTo("EXTRACTED");
        assertThat(response.sizeBytes()).isEqualTo("hello world".getBytes().length);

        ArgumentCaptor<DocumentUploaded> eventCaptor = ArgumentCaptor.forClass(DocumentUploaded.class);
        verify(kafkaTemplate).send(eq("talent.document-uploaded"), anyString(), eventCaptor.capture());
        DocumentUploaded event = eventCaptor.getValue();
        assertThat(event.candidateProfileId()).isEqualTo(profileId);
        assertThat(event.candidateUserId()).isEqualTo(userId);
        assertThat(event.documentType()).isEqualTo("RESUME");
        assertThat(event.fileKey()).contains(profileId.toString()).contains("resume.pdf");
    }

    @Test
    void upload_extractionFailure_stillSavesDocumentAsFailedRatherThanThrowing() {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        UserPrincipal principal = candidate(userId);

        CandidateProfile profile = CandidateProfile.builder()
                .userId(userId).fullName("Arjun Mehta").email("arjun@example.com").build();
        profile.setId(profileId);

        MockMultipartFile file = new MockMultipartFile(
                "file", "corrupt.pdf", "application/pdf", "not really a pdf".getBytes());

        when(candidateProfileService.getMyProfileEntity(principal)).thenReturn(profile);
        when(documentTextExtractor.extractText(any(InputStream.class))).thenReturn(null);
        when(objectStorageService.upload(anyString(), any(InputStream.class), anyLong(), anyString()))
                .thenAnswer(inv -> inv.getArgument(0));
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> {
            Document saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        stubKafkaSendToSucceed();

        DocumentResponse response = documentService.upload(principal, DocumentType.RESUME, file);

        assertThat(response.extractionStatus()).isEqualTo("FAILED");

        ArgumentCaptor<Document> documentCaptor = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository).save(documentCaptor.capture());
        assertThat(documentCaptor.getValue().getExtractionStatus()).isEqualTo(ExtractionStatus.FAILED);
        assertThat(documentCaptor.getValue().getExtractedText()).isNull();
        assertThat(documentCaptor.getValue().getExtractedAt()).isNull();
    }

    @Test
    void getMatchingProfile_returnsNullResumeTextWhenNoResumeUploaded() {
        UUID profileId = UUID.randomUUID();

        when(educationRecordRepository.findAllByCandidateId(profileId)).thenReturn(List.of());
        when(credentialRepository.findAllByCandidateId(profileId)).thenReturn(List.of());
        when(documentRepository.findAllByCandidateIdAndDocumentTypeAndDeletedAtIsNullOrderByCreatedAtDesc(
                profileId, DocumentType.RESUME)).thenReturn(List.of());

        MatchingProfileResponse response = documentService.getMatchingProfile(profileId);

        assertThat(response.candidateProfileId()).isEqualTo(profileId);
        assertThat(response.resumeText()).isNull();
        assertThat(response.educationRecords()).isEmpty();
        assertThat(response.credentials()).isEmpty();
    }

    @Test
    void getMatchingProfile_returnsLatestExtractedResumeTextAndMapsEducationAndCredentials() {
        UUID profileId = UUID.randomUUID();

        EducationRecord education = EducationRecord.builder()
                .degree("M.Tech").fieldOfStudy("CS").institutionName("IIT Bombay")
                .startYear((short) 2018).endYear((short) 2020).grade("A").isHighest(true)
                .build();
        Credential credential = Credential.builder()
                .credentialType("NET").issuingBody("UGC")
                .verificationStatus(Credential.VerificationStatus.VERIFIED)
                .build();

        Document resume = Document.builder()
                .documentType(DocumentType.RESUME)
                .fileKey("k").originalFilename("resume.pdf").contentType("application/pdf")
                .sizeBytes(100)
                .extractionStatus(ExtractionStatus.EXTRACTED)
                .extractedText("Experienced software engineer")
                .build();

        when(educationRecordRepository.findAllByCandidateId(profileId)).thenReturn(List.of(education));
        when(credentialRepository.findAllByCandidateId(profileId)).thenReturn(List.of(credential));
        when(documentRepository.findAllByCandidateIdAndDocumentTypeAndDeletedAtIsNullOrderByCreatedAtDesc(
                profileId, DocumentType.RESUME)).thenReturn(List.of(resume));

        MatchingProfileResponse response = documentService.getMatchingProfile(profileId);

        assertThat(response.resumeText()).isEqualTo("Experienced software engineer");
        assertThat(response.educationRecords()).hasSize(1);
        assertThat(response.educationRecords().get(0).degree()).isEqualTo("M.Tech");
        assertThat(response.educationRecords().get(0).startYear()).isEqualTo(2018);
        assertThat(response.credentials()).hasSize(1);
        assertThat(response.credentials().get(0).credentialType()).isEqualTo("NET");
        assertThat(response.credentials().get(0).verificationStatus()).isEqualTo("VERIFIED");
    }

    @Test
    void getMatchingProfile_returnsNullResumeTextWhenLatestResumeExtractionFailed() {
        UUID profileId = UUID.randomUUID();

        Document resume = Document.builder()
                .documentType(DocumentType.RESUME)
                .fileKey("k").originalFilename("resume.pdf").contentType("application/pdf")
                .sizeBytes(100)
                .extractionStatus(ExtractionStatus.FAILED)
                .build();

        when(educationRecordRepository.findAllByCandidateId(profileId)).thenReturn(List.of());
        when(credentialRepository.findAllByCandidateId(profileId)).thenReturn(List.of());
        when(documentRepository.findAllByCandidateIdAndDocumentTypeAndDeletedAtIsNullOrderByCreatedAtDesc(
                profileId, DocumentType.RESUME)).thenReturn(List.of(resume));

        MatchingProfileResponse response = documentService.getMatchingProfile(profileId);

        assertThat(response.resumeText()).isNull();
    }
}
