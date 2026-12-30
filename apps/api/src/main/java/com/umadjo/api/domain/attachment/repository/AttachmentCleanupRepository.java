package com.umadjo.api.domain.attachment.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.umadjo.api.domain.attachment.entity.AttachmentCleanup;

public interface AttachmentCleanupRepository extends JpaRepository<AttachmentCleanup, UUID> {

    List<AttachmentCleanup> findAllByOrderByCreatedAtDesc();
}
