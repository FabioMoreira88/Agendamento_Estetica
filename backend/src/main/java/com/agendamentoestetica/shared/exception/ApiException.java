package com.agendamentoestetica.shared.exception;

import com.agendamentoestetica.shared.enums.ErrorCode;

/** Erro de negócio cuja mensagem pode ser mostrada ao usuário. */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;

    public ApiException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public static ApiException notFound(String message) {
        return new ApiException(ErrorCode.NOT_FOUND, message);
    }

    public static ApiException invalid(String message) {
        return new ApiException(ErrorCode.INVALID_REQUEST, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(ErrorCode.CONFLICT, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(ErrorCode.FORBIDDEN, message);
    }

    public static ApiException staleVersion() {
        return new ApiException(
                ErrorCode.STALE_VERSION, "Este registro foi alterado por outra pessoa. Atualize e tente novamente.");
    }

    public ErrorCode code() {
        return code;
    }
}
