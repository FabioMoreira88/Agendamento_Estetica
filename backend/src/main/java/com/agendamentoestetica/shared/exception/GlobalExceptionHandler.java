package com.agendamentoestetica.shared.exception;

import com.agendamentoestetica.shared.dto.ApiProblem;
import com.agendamentoestetica.shared.dto.ApiProblem.FieldProblem;
import com.agendamentoestetica.shared.enums.ErrorCode;
import jakarta.persistence.OptimisticLockException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler
    public ResponseEntity<Object> handle(ApiException ex) {
        return respond(ApiProblem.of(ex.code(), ex.getMessage()));
    }

    @ExceptionHandler
    public ResponseEntity<Object> handle(OptimisticLockingFailureException ex) {
        return handle(ApiException.staleVersion());
    }

    /** A mesma situação, quando vem direto do EntityManager e o Spring não traduz a exceção. */
    @ExceptionHandler
    public ResponseEntity<Object> handle(OptimisticLockException ex) {
        return handle(ApiException.staleVersion());
    }

    @ExceptionHandler
    public ResponseEntity<Object> handle(DataIntegrityViolationException ex) {
        log.warn("Gravação recusada pelo banco", ex);
        return respond(ApiProblem.of(ErrorCode.CONFLICT, "Os dados conflitam com um registro existente."));
    }

    @ExceptionHandler
    public ResponseEntity<Object> handle(AccessDeniedException ex) {
        return respond(ApiProblem.of(ErrorCode.FORBIDDEN, "Você não tem permissão para esta ação."));
    }

    @ExceptionHandler
    public ResponseEntity<Object> handle(Exception ex) {
        log.error("Erro inesperado", ex);
        return respond(ApiProblem.of(ErrorCode.INTERNAL_ERROR, "Ocorreu um erro inesperado. Tente novamente."));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> fields = ex.getBindingResult().getAllErrors().stream()
                .map(error -> new FieldProblem(
                        error instanceof FieldError field ? field.getField() : error.getObjectName(),
                        error.getDefaultMessage()))
                .toList();
        return invalid(fields);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> fields = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(MessageSourceResolvable::getDefaultMessage)
                        .map(message ->
                                new FieldProblem(result.getMethodParameter().getParameterName(), message)))
                .toList();
        return invalid(fields);
    }

    /** Demais erros do Spring MVC, como JSON malformado, método não aceito ou rota inexistente. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            return handle(ex);
        }
        ErrorCode code = status.isSameCodeAs(HttpStatus.NOT_FOUND) ? ErrorCode.NOT_FOUND : ErrorCode.INVALID_REQUEST;
        String detail = code == ErrorCode.NOT_FOUND ? "Endereço não encontrado." : "A requisição é inválida.";
        ApiProblem problem = new ApiProblem(
                HttpStatus.valueOf(status.value()).getReasonPhrase(), status.value(), detail, code, null);
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    private static ResponseEntity<Object> invalid(List<FieldProblem> fields) {
        return respond(ApiProblem.of(ErrorCode.VALIDATION_ERROR, "Confira os campos informados.", fields));
    }

    private static ResponseEntity<Object> respond(ApiProblem problem) {
        return ResponseEntity.status(problem.status())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
