package com.agendamentoestetica.finance.dto;

import com.agendamentoestetica.shared.PhoneFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class SupplierDtos {

    private SupplierDtos() {}

    @Schema(name = "CreateSupplierRequest")
    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 20) @Schema(description = "CNPJ ou CPF") String document,
            @Pattern(regexp = PhoneFormat.REGEX_OR_EMPTY, message = PhoneFormat.MESSAGE) @Size(max = 20) String phone,
            @Email @Size(max = 254) String email,
            @Size(max = 500) String notes) {}

    @Schema(name = "UpdateSupplierRequest", description = "Substitui todos os campos")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 20) @Schema(description = "CNPJ ou CPF") String document,
            @Pattern(regexp = PhoneFormat.REGEX_OR_EMPTY, message = PhoneFormat.MESSAGE) @Size(max = 20) String phone,
            @Email @Size(max = 254) String email,
            @Size(max = 500) String notes,
            @NotNull Boolean active) {}

    @Schema(name = "Supplier")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String document,
            String phone,
            String email,
            String notes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
