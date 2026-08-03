package com.gurukul.api.talent.repository;

import com.gurukul.api.talent.entity.Credential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CredentialRepository extends JpaRepository<Credential, UUID> {

    List<Credential> findAllByCandidateId(UUID candidateId);
}
