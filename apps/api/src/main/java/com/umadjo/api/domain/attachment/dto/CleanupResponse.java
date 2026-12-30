package com.umadjo.api.domain.attachment.dto;

public record CleanupResponse(int count, long bytesFreed, String backupFileName) {
}
