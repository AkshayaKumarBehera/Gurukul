package com.gurukul.talent.service;

import com.gurukul.common.event.DocumentUploaded;
import com.gurukul.common.event.KafkaTopics;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.talent.dto.DocumentResponse;
import com.gurukul.talent.dto.MatchingProfileResponse;
import com.gurukul.talent.dto.MatchingProfileResponse.CredentialSummary;
import com.gurukul.talent.dto.MatchingProfileResponse.EducationRecordSummary;
import com.gurukul.talent.entity.CandidateProfile;
import com.gurukul.talent.entity.Credential;
import com.gurukul.talent.entity.Document;
import com.gurukul.talent.entity.DocumentType;
import com.gurukul.talent.entity.EducationRecord;
import com.gurukul.talent.entity.ExtractionStatus;
import com.gurukul.talent.repository.CredentialRepository;
import com.gurukul.talent.repository.DocumentRepository;
import com.gurukul.talent.repository.EducationRecordRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final CandidateProfileService candidateProfileService;
    private final DocumentRepository documentRepository;
    private final EducationRecordRepository educationRecordRepository;
    private final CredentialRepository credentialRepository;
    private final ObjectStorageService objectStorageService;
    private final DocumentTextExtractor documentTextExtractor;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public DocumentResponse upload(UserPrincipal candidate, DocumentType documentType, MultipartFile file) {
        CandidateProfile profile = candidateProfileService.getMyProfileEntity(candidate);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded file " + file.getOriginalFilename(), e);
        }

        String fileKey = "%s/%s/%s-%s".formatted(
                profile.getId(), documentType, UUID.randomUUID(), file.getOriginalFilename());

        objectStorageService.upload(
                fileKey, new ByteArrayInputStream(bytes), bytes.length, file.getContentType());

        String extractedText = documentTextExtractor.extractText(new ByteArrayInputStream(bytes));
        boolean extracted = extractedText != null;

        Document document = documentRepository.save(Document.builder()
                .candidate(profile)
                .documentType(documentType)
                .fileKey(fileKey)
                .originalFilename(file.getOriginalFilename())
                .contentType(file.getContentType())
                .sizeBytes(bytes.length)
                .extractionStatus(extracted ? ExtractionStatus.EXTRACTED : ExtractionStatus.FAILED)
                .extractedText(extracted ? extractedText : null)
                .extractedAt(extracted ? Instant.now() : null)
                .build());

        publishDocumentUploaded(document, profile, candidate);

        return DocumentResponse.from(document);
    }

    public MatchingProfileResponse getMatchingProfile(UUID candidateProfileId) {
        List<EducationRecordSummary> educationRecords = educationRecordRepository
                .findAllByCandidateId(candidateProfileId).stream()
                .map(DocumentService::toEducationSummary)
                .toList();

        List<CredentialSummary> credentials = credentialRepository
                .findAllByCandidateId(candidateProfileId).stream()
                .map(DocumentService::toCredentialSummary)
                .toList();

        String resumeText = documentRepository
                .findAllByCandidateIdAndDocumentTypeAndDeletedAtIsNullOrderByCreatedAtDesc(
                        candidateProfileId, DocumentType.RESUME)
                .stream()
                .findFirst()
                .filter(document -> document.getExtractionStatus() == ExtractionStatus.EXTRACTED)
                .map(Document::getExtractedText)
                .orElse(null);

        return new MatchingProfileResponse(candidateProfileId, educationRecords, credentials, resumeText);
    }

    private void publishDocumentUploaded(Document document, CandidateProfile profile, UserPrincipal candidate) {
        DocumentUploaded event = new DocumentUploaded(
                document.getId(),
                profile.getId(),
                candidate.getId(),
                document.getDocumentType().name(),
                document.getFileKey(),
                document.getCreatedAt());

        kafkaTemplate.send(KafkaTopics.DOCUMENT_UPLOADED, document.getId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish document-uploaded event for {}", document.getId(), ex);
                    } else {
                        log.info("Published document-uploaded event for {}", document.getId());
                    }
                });
    }

    private static EducationRecordSummary toEducationSummary(EducationRecord e) {
        return new EducationRecordSummary(
                e.getDegree(),
                e.getFieldOfStudy(),
                e.getInstitutionName(),
                e.getStartYear() == null ? null : e.getStartYear().intValue(),
                e.getEndYear() == null ? null : e.getEndYear().intValue(),
                e.getGrade(),
                e.isHighest());
    }

    private static CredentialSummary toCredentialSummary(Credential c) {
        return new CredentialSummary(
                c.getCredentialType(),
                c.getIssuingBody(),
                c.getVerificationStatus().name());
    }
}
