package com.umadjo.api.domain.attachment.dto;

import java.io.InputStream;

public record AttachmentContent(String fileName, String contentType, long sizeBytes, InputStream content) {}
