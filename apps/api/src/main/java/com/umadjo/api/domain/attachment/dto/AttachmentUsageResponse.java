package com.umadjo.api.domain.attachment.dto;

public record AttachmentUsageResponse(long usedBytes, long quotaBytes, long count) {
}
