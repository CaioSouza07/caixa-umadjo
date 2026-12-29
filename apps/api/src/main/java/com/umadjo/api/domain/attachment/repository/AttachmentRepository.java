package com.umadjo.api.domain.attachment.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.umadjo.api.domain.attachment.entity.Attachment;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {
}
