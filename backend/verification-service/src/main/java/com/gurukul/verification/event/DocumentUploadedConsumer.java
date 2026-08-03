package com.gurukul.verification.event;

import com.gurukul.common.event.DocumentUploaded;
import com.gurukul.common.event.KafkaTopics;
import com.gurukul.verification.entity.DocumentType;
import com.gurukul.verification.entity.SubjectType;
import com.gurukul.verification.entity.VerificationRequest;
import com.gurukul.verification.entity.VerificationRequestStatusHistory;
import com.gurukul.verification.entity.VerificationStatus;
import com.gurukul.verification.repository.VerificationRequestRepository;
import com.gurukul.verification.repository.VerificationRequestStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Reacts to talent.document-uploaded and opens a {@link VerificationRequest}
 * for the documents that actually need a human platform-ops reviewer.
 *
 * <p>RESUME and OTHER are skipped entirely (no-op, just logged) — a resume
 * isn't a credential/identity claim to verify, and OTHER is a catch-all with
 * no defined verification meaning yet. Only DEGREE_CERTIFICATE and ID_PROOF
 * create a request.
 */
@Component
@RequiredArgsConstructor
public class DocumentUploadedConsumer {

    private static final Logger log = LoggerFactory.getLogger(DocumentUploadedConsumer.class);

    /** The only document types that open a verification request; everything else is skipped. */
    private static final Set<DocumentType> VERIFIABLE_TYPES = Set.of(DocumentType.DEGREE_CERTIFICATE, DocumentType.ID_PROOF);

    private final VerificationRequestRepository verificationRequestRepository;
    private final VerificationRequestStatusHistoryRepository historyRepository;

    @KafkaListener(topics = KafkaTopics.DOCUMENT_UPLOADED, groupId = "verification-service")
    @Transactional
    public void onDocumentUploaded(DocumentUploaded event) {
        DocumentType documentType;
        try {
            documentType = DocumentType.valueOf(event.documentType());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown documentType '{}' on document {}, skipping", event.documentType(), event.documentId());
            return;
        }

        if (!VERIFIABLE_TYPES.contains(documentType)) {
            log.info("Document {} is {} — no manual review needed, skipping", event.documentId(), documentType);
            return;
        }

        SubjectType subjectType = toSubjectType(documentType);

        VerificationRequest request = VerificationRequest.builder()
                .candidateProfileId(event.candidateProfileId())
                .candidateUserId(event.candidateUserId())
                .documentId(event.documentId())
                .documentType(documentType)
                .subjectType(subjectType)
                // subjectId intentionally left null — see VerificationRequest field javadoc.
                .status(VerificationStatus.PENDING)
                .build();
        request = verificationRequestRepository.save(request);

        historyRepository.save(VerificationRequestStatusHistory.builder()
                .verificationRequestId(request.getId())
                .fromStatus(null)
                .toStatus(VerificationStatus.PENDING)
                .changedBy(null)
                .note("Created from talent.document-uploaded")
                .build());

        log.info("Opened verification request {} for document {} ({})", request.getId(), event.documentId(), documentType);
    }

    /**
     * Only DEGREE_CERTIFICATE and ID_PROOF ever reach here (RESUME/OTHER are
     * skipped above), so this mapping only needs two real cases. It looks
     * incomplete against the full DocumentType enum, but isn't — the other
     * two values never produce a VerificationRequest at all, so subjectType
     * for them is never computed. DEGREE_CERTIFICATE evidences an academic
     * qualification (EDUCATION_RECORD); ID_PROOF evidences the candidate's
     * identity (IDENTITY). CREDENTIAL is reserved for a future document type
     * that's credential-shaped but not itself an education record or an ID.
     */
    private SubjectType toSubjectType(DocumentType documentType) {
        return switch (documentType) {
            case DEGREE_CERTIFICATE -> SubjectType.EDUCATION_RECORD;
            case ID_PROOF -> SubjectType.IDENTITY;
            default -> SubjectType.CREDENTIAL;
        };
    }
}
