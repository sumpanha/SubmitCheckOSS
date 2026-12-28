package com.submitcheck.similarity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuthorizedCorpusDocumentRepository extends JpaRepository<AuthorizedCorpusDocument, UUID> {
    List<AuthorizedCorpusDocument> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);
}
