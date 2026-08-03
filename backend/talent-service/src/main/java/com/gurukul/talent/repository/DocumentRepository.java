package com.gurukul.talent.repository;

import com.gurukul.talent.entity.Document;
import com.gurukul.talent.entity.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findAllByCandidateIdAndDocumentTypeAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID candidateId, DocumentType documentType);
}
