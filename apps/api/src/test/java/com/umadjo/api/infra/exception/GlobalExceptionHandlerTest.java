package com.umadjo.api.infra.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.method.annotation.ExceptionHandlerMethodResolver;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.server.ResponseStatusException;

import com.umadjo.api.domain.user.dto.CreateUserRequest;
import com.umadjo.api.infra.authentication.controller.AuthController;
import com.umadjo.api.infra.exception.dto.ErrorResponse;
import com.umadjo.api.infra.exception.dto.FieldErrorResponse;
import com.umadjo.api.infra.exception.exceptions.AttachmentArchivedException;
import com.umadjo.api.infra.exception.exceptions.AttachmentNotFoundException;
import com.umadjo.api.infra.exception.exceptions.AttachmentTooLargeException;
import com.umadjo.api.infra.exception.exceptions.CanteenNotFoundException;
import com.umadjo.api.infra.exception.exceptions.DebtorNotFoundException;
import com.umadjo.api.infra.exception.exceptions.FiadoAlreadyResolvedException;
import com.umadjo.api.infra.exception.exceptions.FiadoNotFoundException;
import com.umadjo.api.infra.exception.exceptions.InvalidAttachmentException;
import com.umadjo.api.infra.exception.exceptions.InvalidPasswordException;
import com.umadjo.api.infra.exception.exceptions.InvalidPeriodException;
import com.umadjo.api.infra.exception.exceptions.NoOpenFiadosException;
import com.umadjo.api.infra.exception.exceptions.StorageException;
import com.umadjo.api.infra.exception.exceptions.StorageObjectNotFoundException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotEditableException;
import com.umadjo.api.infra.exception.exceptions.TransactionNotFoundException;
import com.umadjo.api.infra.exception.exceptions.UserAlreadyExistsException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    /** Mesmo mecanismo que o Spring MVC usa para decidir qual @ExceptionHandler trata cada exceção. */
    private static final ExceptionHandlerMethodResolver RESOLVER = new ExceptionHandlerMethodResolver(GlobalExceptionHandler.class);

    private static String handlerChosenBySpringFor(Exception ex) {
        return RESOLVER.resolveMethod(ex).getName();
    }

    /** Todo erro precisa sair com status HTTP == code do corpo. */
    private void assertError(ResponseEntity<ErrorResponse> response, HttpStatus status, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo(status.value());
        assertThat(response.getBody().message()).isEqualTo(message);
    }

    @Test
    @DisplayName("validação: 400 com um item em details por campo inválido")
    void validation() throws Exception {
        var bindingResult = new BeanPropertyBindingResult(new Object(), "data");
        bindingResult.addError(new FieldError("data", "email", "Formato de e-mail inválido"));
        bindingResult.addError(new FieldError("data", "password", "Senha é obrigatória"));
        var parameter = new MethodParameter(AuthController.class.getMethod("register", CreateUserRequest.class), 0);

        var response = handler.handleValidation(new MethodArgumentNotValidException(parameter, bindingResult));

        assertError(response, HttpStatus.BAD_REQUEST, "Dados inválidos");
        assertThat(response.getBody().details()).containsExactly(
                new FieldErrorResponse("email", "Formato de e-mail inválido"),
                new FieldErrorResponse("password", "Senha é obrigatória"));
    }

    @Test
    @DisplayName("corpo ilegível: 400 com details vazio")
    void unreadableBody() {
        var ex = new HttpMessageNotReadableException("JSON quebrado", new MockHttpInputMessage(new byte[0]));

        var response = handler.handleUnreadableBody(ex);

        assertError(response, HttpStatus.BAD_REQUEST, "Corpo da requisição inválido");
        assertThat(response.getBody().details()).isEmpty();
    }

    @Test
    @DisplayName("cantina, pessoa ou fiado inexistente: 404 com a mensagem da exceção")
    void canteenResourceNotFound() {
        List<RuntimeException> notFound = List.of(
                new CanteenNotFoundException("Cantina não encontrada"),
                new DebtorNotFoundException("Pessoa não encontrada"),
                new FiadoNotFoundException("Fiado não encontrado"));

        for (RuntimeException ex : notFound) {
            assertThat(handlerChosenBySpringFor(ex)).as(ex.getClass().getSimpleName()).isEqualTo("handleCanteenResourceNotFound");
            assertError(handler.handleCanteenResourceNotFound(ex), HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    @Test
    @DisplayName("fiado já resolvido ou pessoa sem fiado aberto: 409 com a mensagem da exceção")
    void fiadoConflict() {
        List<RuntimeException> conflicts = List.of(
                new FiadoAlreadyResolvedException("Este fiado já foi resolvido."),
                new NoOpenFiadosException("Nenhum fiado em aberto para esta pessoa."));

        for (RuntimeException ex : conflicts) {
            assertThat(handlerChosenBySpringFor(ex)).as(ex.getClass().getSimpleName()).isEqualTo("handleFiadoConflict");
            assertError(handler.handleFiadoConflict(ex), HttpStatus.CONFLICT, ex.getMessage());
        }
    }

    @Test
    @DisplayName("usuário já existe: 409 com a mensagem da exceção")
    void userAlreadyExists() {
        var response = handler.handleUserAlreadyExists(new UserAlreadyExistsException("E-mail informado já cadastrado"));

        assertError(response, HttpStatus.CONFLICT, "E-mail informado já cadastrado");
    }

    @Test
    @DisplayName("senha atual incorreta ou nova igual à atual: 400 Dados inválidos com details no campo, e não 401")
    void invalidPassword() {
        var cases = List.of(
                new InvalidPasswordException("currentPassword", "Senha atual incorreta."),
                new InvalidPasswordException("newPassword", "A nova senha precisa ser diferente da atual."));
        for (InvalidPasswordException ex : cases) {
            assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleInvalidPassword");
            var response = handler.handleInvalidPassword(ex);
            assertError(response, HttpStatus.BAD_REQUEST, "Dados inválidos");
            assertThat(response.getBody().details()).containsExactly(new FieldErrorResponse(ex.getField(), ex.getMessage()));
        }
    }

    @Test
    @DisplayName("falhas de login (senha errada, inexistente, desativado, bloqueado): 401 'E-mail ou senha inválidos'")
    void loginFailures() {
        List<AuthenticationException> loginFailures = List.of(
                new BadCredentialsException("Bad credentials"),
                new UsernameNotFoundException("not found"),
                new DisabledException("User is disabled"),
                new LockedException("User is locked"));

        for (AuthenticationException ex : loginFailures) {
            assertThat(handlerChosenBySpringFor(ex)).as(ex.getClass().getSimpleName()).isEqualTo("handleLoginFailure");
            assertError(handler.handleLoginFailure(ex), HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
        }
    }

    @Test
    @DisplayName("outras falhas de autenticação: 401 'Autenticação necessária' (não fala em e-mail/senha)")
    void otherAuthenticationFailures() {
        var ex = new InsufficientAuthenticationException("Full authentication is required");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleAuthentication");
        assertError(handler.handleAuthentication(ex), HttpStatus.UNAUTHORIZED, "Autenticação necessária");
    }

    @Test
    @DisplayName("autorização negada no controller (ex.: @PreAuthorize): 403, e não 500 pelo handler genérico")
    void accessDenied() {
        List<AccessDeniedException> denied = List.of(
                new AccessDeniedException("Access Denied"),
                new AuthorizationDeniedException("Access Denied"));

        for (AccessDeniedException ex : denied) {
            assertThat(handlerChosenBySpringFor(ex)).as(ex.getClass().getSimpleName()).isEqualTo("handleAccessDenied");
            assertError(handler.handleAccessDenied(ex), HttpStatus.FORBIDDEN, "Você não tem permissão para realizar esta ação");
        }
    }

    @Test
    @DisplayName("exceções do Spring MVC mantêm o status original com mensagem em português")
    void springMvcExceptions() {
        assertError(handler.handleUnexpected(new ResponseStatusException(HttpStatus.NOT_FOUND)),
                HttpStatus.NOT_FOUND, "Recurso não encontrado");
        assertError(handler.handleUnexpected(new HttpRequestMethodNotSupportedException("GET")),
                HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP não suportado para este recurso");
        assertError(handler.handleUnexpected(new HttpMediaTypeNotSupportedException("text/plain")),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type não suportado");
        assertError(handler.handleUnexpected(new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT)),
                HttpStatus.UNPROCESSABLE_CONTENT, "Requisição inválida");
    }

    @Test
    @DisplayName("exceção inesperada: 500 sem vazar detalhes internos")
    void unexpected() {
        var response = handler.handleUnexpected(new IllegalStateException("detalhe interno sensível"));

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor");
        assertThat(response.getBody().details()).isEqualTo(List.of());
    }

    @Test
    @DisplayName("lançamento inexistente: 404 com a mensagem da exceção")
    void transactionNotFound() {
        var ex = new TransactionNotFoundException("Lançamento não encontrado");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleTransactionNotFound");
        assertError(handler.handleTransactionNotFound(ex), HttpStatus.NOT_FOUND, "Lançamento não encontrado");
    }

    @Test
    @DisplayName("lançamento não editável: 409 com a mensagem da exceção")
    void transactionNotEditable() {
        var ex = new TransactionNotEditableException("Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleTransactionNotEditable");
        assertError(handler.handleTransactionNotEditable(ex), HttpStatus.CONFLICT,
                "Este lançamento foi gerado pela Cantina. Altere pela tela Cantina.");
    }

    @Test
    @DisplayName("período inválido: 400 com a mensagem da exceção e details vazio")
    void invalidPeriod() {
        var ex = new InvalidPeriodException("O período pode ter no máximo 36 meses.");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleInvalidPeriod");
        var response = handler.handleInvalidPeriod(ex);
        assertError(response, HttpStatus.BAD_REQUEST, "O período pode ter no máximo 36 meses.");
        assertThat(response.getBody().details()).isEmpty();
    }

    @Test
    @DisplayName("parâmetro com tipo inválido: 400 com details no parâmetro, e não 500")
    void typeMismatch() {
        var ex = new MethodArgumentTypeMismatchException("FOO", Integer.class, "page", null, null);

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleTypeMismatch");
        var response = handler.handleTypeMismatch(ex);
        assertError(response, HttpStatus.BAD_REQUEST, "Dados inválidos");
        assertThat(response.getBody().details()).containsExactly(new FieldErrorResponse("page", "Valor inválido."));
    }

    @Test
    @DisplayName("arquivo ausente ou de tipo não permitido: 400 Dados inválidos com details em file")
    void invalidAttachment() {
        for (String message : List.of("Selecione um arquivo.", "Envie um arquivo PDF, JPG ou PNG.")) {
            var ex = new InvalidAttachmentException(message);

            assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleInvalidAttachment");
            var response = handler.handleInvalidAttachment(ex);
            assertError(response, HttpStatus.BAD_REQUEST, "Dados inválidos");
            assertThat(response.getBody().details()).containsExactly(new FieldErrorResponse("file", message));
        }
    }

    @Test
    @DisplayName("arquivo maior que 5 MB, no service ou no limite do multipart: 413 com a mesma mensagem")
    void attachmentTooLarge() {
        var tooLarge = new AttachmentTooLargeException("Arquivo muito grande: o máximo é 5 MB.");
        var maxUpload = new MaxUploadSizeExceededException(5L * 1024 * 1024);

        assertThat(handlerChosenBySpringFor(tooLarge)).isEqualTo("handleAttachmentTooLarge");
        assertThat(handlerChosenBySpringFor(maxUpload)).isEqualTo("handleMaxUploadSize");
        assertError(handler.handleAttachmentTooLarge(tooLarge), HttpStatus.CONTENT_TOO_LARGE, "Arquivo muito grande: o máximo é 5 MB.");
        assertError(handler.handleMaxUploadSize(maxUpload), HttpStatus.CONTENT_TOO_LARGE, "Arquivo muito grande: o máximo é 5 MB.");
    }

    @Test
    @DisplayName("multipart malformado: 400 Requisição inválida, e não 500")
    void malformedMultipart() {
        var ex = new MultipartException("Failed to parse multipart servlet request");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleMultipart");
        assertError(handler.handleMultipart(ex), HttpStatus.BAD_REQUEST, "Requisição inválida");
    }

    @Test
    @DisplayName("comprovante inexistente: 404; arquivado: 410 com o nome do backup")
    void attachmentNotFoundAndArchived() {
        var notFound = new AttachmentNotFoundException("Comprovante não encontrado");
        var archived = new AttachmentArchivedException("Comprovante arquivado no backup backup-2026-11.zip.");

        assertThat(handlerChosenBySpringFor(notFound)).isEqualTo("handleAttachmentNotFound");
        assertThat(handlerChosenBySpringFor(archived)).isEqualTo("handleAttachmentArchived");
        assertError(handler.handleAttachmentNotFound(notFound), HttpStatus.NOT_FOUND, "Comprovante não encontrado");
        assertError(handler.handleAttachmentArchived(archived), HttpStatus.GONE, "Comprovante arquivado no backup backup-2026-11.zip.");
    }

    @Test
    @DisplayName("arquivo sumiu do storage: 404 com mensagem própria, sem expor a chave")
    void storageObjectNotFound() {
        var ex = new StorageObjectNotFoundException("2026/11/abc.pdf");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleStorageObjectNotFound");
        var response = handler.handleStorageObjectNotFound(ex);
        assertError(response, HttpStatus.NOT_FOUND, "Arquivo do comprovante não encontrado.");
        assertThat(response.getBody().message()).doesNotContain("2026/11");
    }

    @Test
    @DisplayName("falha do storage: 500 genérico, sem vazar a mensagem do provedor")
    void storageFailure() {
        var ex = new StorageException("Falha no storage S3 ao gravar o arquivo 2026/11/abc.pdf no bucket comprovantes");

        assertThat(handlerChosenBySpringFor(ex)).isEqualTo("handleStorage");
        assertError(handler.handleStorage(ex), HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor");
    }
}
