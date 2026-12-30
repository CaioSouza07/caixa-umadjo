package com.umadjo.api.domain.attachment.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.umadjo.api.domain.attachment.backup.BackupFiles;
import com.umadjo.api.domain.attachment.dto.AttachmentUsageResponse;
import com.umadjo.api.domain.attachment.dto.BackupRequest;
import com.umadjo.api.domain.attachment.dto.CleanupHistoryResponse;
import com.umadjo.api.domain.attachment.dto.CleanupPreviewResponse;
import com.umadjo.api.domain.attachment.dto.CleanupRequest;
import com.umadjo.api.domain.attachment.dto.CleanupResponse;
import com.umadjo.api.domain.attachment.dto.GeneratedBackup;
import com.umadjo.api.domain.attachment.service.AttachmentAdminService;
import com.umadjo.api.domain.attachment.service.AttachmentBackupService;
import com.umadjo.api.domain.attachment.service.AttachmentCleanupService;
import com.umadjo.api.domain.user.entity.User;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/admin/attachments")
@RequiredArgsConstructor
public class AttachmentAdminController {

    public static final String HEADER_ID = "X-Backup-Id";
    public static final String HEADER_SHA256 = "X-Backup-Sha256";
    public static final String HEADER_ATTACHMENT_COUNT = "X-Backup-Attachment-Count";
    public static final String HEADER_TRANSACTION_COUNT = "X-Backup-Transaction-Count";
    private static final int BUFFER_SIZE = 64 * 1024;

    private final AttachmentAdminService adminService;
    private final AttachmentBackupService backupService;
    private final AttachmentCleanupService cleanupService;

    @GetMapping("/usage")
    public ResponseEntity<AttachmentUsageResponse> usage() {
        return ResponseEntity.ok(adminService.usage());
    }

    @GetMapping("/cleanup-preview")
    public ResponseEntity<CleanupPreviewResponse> preview(@RequestParam(required = false) String until) {
        return ResponseEntity.ok(adminService.preview(until));
    }

    @PostMapping("/backups")
    public void backup(@AuthenticationPrincipal User user, @RequestBody BackupRequest request, HttpServletResponse response) {
        GeneratedBackup backup = backupService.create(request.until(), user.getName());
        try {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/zip");
            response.setContentLengthLong(backup.sizeBytes());
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + backup.fileName() + "\"");
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            response.setHeader(HEADER_ID, backup.id().toString());
            response.setHeader(HEADER_SHA256, backup.sha256());
            response.setHeader(HEADER_ATTACHMENT_COUNT, Integer.toString(backup.attachmentCount()));
            response.setHeader(HEADER_TRANSACTION_COUNT, Integer.toString(backup.transactionCount()));
            send(backup, response);
        } finally {
            BackupFiles.deleteQuietly(backup.file());
        }
    }

    @PostMapping("/cleanups")
    public ResponseEntity<CleanupResponse> cleanup(@AuthenticationPrincipal User user, @RequestBody CleanupRequest request) {
        return ResponseEntity.ok(cleanupService.cleanup(request, user.getName()));
    }

    @GetMapping("/cleanups")
    public ResponseEntity<List<CleanupHistoryResponse>> history() {
        return ResponseEntity.ok(cleanupService.history());
    }

    private static void send(GeneratedBackup backup, HttpServletResponse response) {
        long sent = 0;
        try (InputStream in = Files.newInputStream(backup.file())) {
            OutputStream out = response.getOutputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                out.write(buffer, 0, read);
                sent += read;
            }
            out.flush();
        } catch (IOException ex) {
            log.warn("Download do backup {} interrompido depois de {} de {} bytes: {}", backup.fileName(), sent,
                    backup.sizeBytes(), ex.getMessage());
        }
    }
}
