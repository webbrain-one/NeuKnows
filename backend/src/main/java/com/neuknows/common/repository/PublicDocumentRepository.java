package com.neuknows.common.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.neuknows.common.entity.PublicDocument;

@Repository
public interface PublicDocumentRepository extends JpaRepository<PublicDocument, Long> {
}