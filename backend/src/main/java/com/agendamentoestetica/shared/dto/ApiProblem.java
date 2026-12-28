package com.agendamentoestetica.shared.dto;

import com.agendamentoestetica.shared.enums.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Corpo único de erro da API, no formato RFC 9457. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiProblem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Mensagem para o usuário") String detail,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ErrorCode code,
        @Schema(description = "Campos inválidos, quando o código é VALIDATION_ERROR") List<FieldProblem> fields) {

    public record FieldProblem(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String field,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String message) {}

    public static ApiProblem of(ErrorCode code, String detail) {
        return of(code, detail, null);
    }

    public static ApiProblem of(ErrorCode code, String detail, List<FieldProblem> fields) {
        return new ApiProblem(code.status().getReasonPhrase(), code.status().value(), detail, code, fields);
    }
}
