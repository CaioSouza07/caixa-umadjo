package com.umadjo.api.domain.attachment.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AttachmentFileTypeTest {

    static final byte[] PDF = "%PDF-1.7\n%âãÏÓ\n".getBytes(StandardCharsets.ISO_8859_1);
    static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 'J', 'F', 'I', 'F' };
    static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0x00, 0x00, 0x00, 0x0D, 'I', 'H', 'D', 'R' };
    static final byte[] EXE = { 'M', 'Z', (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00, 0x04, 0x00 };

    @Test
    @DisplayName("PDF, JPEG e PNG válidos são reconhecidos pela assinatura, com Content-Type e extensão")
    void validTypes() {
        assertThat(AttachmentFileType.detect(PDF)).contains(AttachmentFileType.PDF);
        assertThat(AttachmentFileType.detect(JPEG)).contains(AttachmentFileType.JPEG);
        assertThat(AttachmentFileType.detect(PNG)).contains(AttachmentFileType.PNG);
        assertThat(AttachmentFileType.PDF.contentType()).isEqualTo("application/pdf");
        assertThat(AttachmentFileType.JPEG.contentType()).isEqualTo("image/jpeg");
        assertThat(AttachmentFileType.PNG.contentType()).isEqualTo("image/png");
        assertThat(AttachmentFileType.JPEG.extension()).isEqualTo("jpg");
    }

    @Test
    @DisplayName(".exe, texto, GIF, assinatura cortada, vazio e null são recusados")
    void invalidTypes() {
        assertThat(AttachmentFileType.detect(EXE)).isEmpty();
        assertThat(AttachmentFileType.detect("isto é um texto".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(AttachmentFileType.detect("GIF89a".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(AttachmentFileType.detect(new byte[] { '%', 'P', 'D', 'F' })).isEmpty();
        assertThat(AttachmentFileType.detect(new byte[] { (byte) 0x89, 'P', 'N', 'G' })).isEmpty();
        assertThat(AttachmentFileType.detect(new byte[0])).isEmpty();
        assertThat(AttachmentFileType.detect(null)).isEmpty();
    }
}
