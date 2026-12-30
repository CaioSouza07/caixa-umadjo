package com.umadjo.api.infra.exception;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import com.umadjo.api.infra.exception.dto.ErrorResponse;
import com.umadjo.api.infra.exception.dto.FieldErrorResponse;
import com.umadjo.api.infra.exception.exceptions.AttachmentArchivedException;
import com.umadjo.api.infra.exception.exceptions.AttachmentNotFoundException;
import com.umadjo.api.infra.exception.exceptions.AttachmentTooLargeException;
import com.umadjo.api.infra.exception.exceptions.BackupFailedException;
import com.umadjo.api.infra.exception.exceptions.BackupNotFoundException;
import com.umadjo.api.infra.exception.exceptions.BackupNotUsableException;
import com.umadjo.api.infra.exception.exceptions.CanteenNotFoundException;
import com.umadjo.api.infra.exception.exceptions.DebtorNotFoundException;
import com.umadjo.api.infra.exception.exceptions.FiadoAlreadyResolvedException;
import com.umadjo.api.infra.exception.exceptions.FiadoNotFoundException;
import com.umadjo.api.infra.exception.exceptions.InvalidAttachmentException;
import com.umadjo.api.infra.exception.exceptions.InvalidFieldException;
import com.umadjo.api.infra.exception.exceptions.InvalidPasswordException;
import com.umadjo.api.infra.exception.exceptions.InvalidPeriodException;
import com.umadjo.api.infra.exception.exceptions.NoOpenFiadosException;
import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;
import com.umadjo.api.infra.exception.exceptions.StorageQuotaExceededException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotEditableException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotFoundException;
import com.umadjo.api.infra.exception.exceptions.UserAlreadyExistsException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    static final String ATTACHMENT_TOO_LARGE = "Arquivo muito grande: o máximo é 5 MB.";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorResponse> details = ex.getFieldErrors().stream()
                .map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Dados inválidos", details);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(HandlerMethodValidationException ex) {
        List<FieldErrorResponse> details = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new FieldErrorResponse(result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Dados inválidos", details);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Dados inválidos", List.of(new FieldErrorResponse(ex.getName(), "Valor inválido.")));
    }

    @ExceptionHandler(InvalidPeriodException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPeriod(InvalidPeriodException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTransactionNotFound(TransactionNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(TransactionNotEditableException.class)
    public ResponseEntity<ErrorResponse> handleTransactionNotEditable(TransactionNotEditableException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({ CanteenNotFoundException.class, DebtorNotFoundException.class, FiadoNotFoundException.class })
    public ResponseEntity<ErrorResponse> handleCanteenResourceNotFound(RuntimeException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({ FiadoAlreadyResolvedException.class, NoOpenFiadosException.class })
    public ResponseEntity<ErrorResponse> handleFiadoConflict(RuntimeException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidAttachmentException.class)
    public ResponseEntity<ErrorResponse> handleInvalidAttachment(InvalidAttachmentException ex) {
        return build(HttpStatus.BAD_REQUEST, "Dados inválidos",
                List.of(new FieldErrorResponse(InvalidAttachmentException.FIELD, ex.getMessage())));
    }

    @ExceptionHandler(AttachmentTooLargeException.class)
    public ResponseEntity<ErrorResponse> handleAttachmentTooLarge(AttachmentTooLargeException ex) {
        return build(HttpStatus.CONTENT_TOO_LARGE, ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return build(HttpStatus.CONTENT_TOO_LARGE, ATTACHMENT_TOO_LARGE);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErrorResponse> handleMultipart(MultipartException ex) {
        return build(HttpStatus.BAD_REQUEST, "Requisição inválida");
    }

    @ExceptionHandler(AttachmentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAttachmentNotFound(AttachmentNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(AttachmentArchivedException.class)
    public ResponseEntity<ErrorResponse> handleAttachmentArchived(AttachmentArchivedException ex) {
        return build(HttpStatus.GONE, ex.getMessage());
    }

    @ExceptionHandler(StorageObjectNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStorageObjectNotFound(StorageObjectNotFoundException ex) {
        log.error("Comprovante sem arquivo no storage: chave {}", ex.getKey());
        return build(HttpStatus.NOT_FOUND, "Arquivo do comprovante não encontrado.");
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ErrorResponse> handleStorage(StorageException ex) {
        log.error("Falha no storage de anexos", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor");
    }

    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ErrorResponse> handleInvalidField(InvalidFieldException ex) {
        return build(HttpStatus.BAD_REQUEST, "Dados inválidos", List.of(new FieldErrorResponse(ex.getField(), ex.getMessage())));
    }

    @ExceptionHandler(StorageQuotaExceededException.class)
    public ResponseEntity<ErrorResponse> handleStorageQuotaExceeded(StorageQuotaExceededException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(BackupNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleBackupNotFound(BackupNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(BackupNotUsableException.class)
    public ResponseEntity<ErrorResponse> handleBackupNotUsable(BackupNotUsableException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(BackupFailedException.class)
    public ResponseEntity<ErrorResponse> handleBackupFailed(BackupFailedException ex) {
        log.error("Falha ao gerar o backup de anexos: {}", ex.getMessage(), ex.getCause());
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido");
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPassword(InvalidPasswordException ex) {
        return build(HttpStatus.BAD_REQUEST, "Dados inválidos",
                List.of(new FieldErrorResponse(ex.getField(), ex.getMessage())));
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyExists(UserAlreadyExistsException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({ BadCredentialsException.class, UsernameNotFoundException.class, AccountStatusException.class })
    public ResponseEntity<ErrorResponse> handleLoginFailure(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Autenticação necessária");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "Você não tem permissão para realizar esta ação");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            return build(status, messageFor(status));
        }
        log.error("Erro não tratado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor");
    }

    private String messageFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> "Recurso não encontrado";
            case 405 -> "Método HTTP não suportado para este recurso";
            case 406 -> "Formato de resposta não suportado";
            case 415 -> "Content-Type não suportado";
            default -> status.is4xxClientError() ? "Requisição inválida" : "Erro interno no servidor";
        };
    }

    private ResponseEntity<ErrorResponse> build(HttpStatusCode status, String message) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status, message));
    }

    private ResponseEntity<ErrorResponse> build(HttpStatusCode status, String message, List<FieldErrorResponse> details) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status, message, details));
    }
}
