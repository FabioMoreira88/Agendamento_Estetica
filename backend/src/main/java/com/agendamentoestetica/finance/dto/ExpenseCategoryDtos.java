package com.agendamentoestetica.finance.dto;

import com.agendamentoestetica.finance.enums.ExpenseKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class ExpenseCategoryDtos {

    private ExpenseCategoryDtos() {}

    @Schema(name = "CreateExpenseCategoryRequest")
    public record CreateRequest(@NotBlank @Size(max = 80) String name, @NotNull ExpenseKind kind) {}

    @Schema(name = "UpdateExpenseCategoryRequest", description = "Substitui todos os campos")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotBlank @Size(max = 80) String name,
            @NotNull ExpenseKind kind,
            @NotNull Boolean active) {}

    @Schema(name = "ExpenseCategory")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ExpenseKind kind,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
