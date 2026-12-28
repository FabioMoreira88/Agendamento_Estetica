package com.agendamentoestetica.client.dto;

import com.agendamentoestetica.client.validation.Cpf;
import com.agendamentoestetica.shared.PhoneFormat;
import com.agendamentoestetica.shared.entity.Address;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ClientDtos {

    private static final String DUPLICATE_PHONE_HELP =
            "Sem isto, um telefone que já é de outro cliente é recusado com DUPLICATE_PHONE";

    private static final String UPDATE_EXISTING_HELP =
            "Sem isto, um e-mail que já é de outro cliente é recusado com DUPLICATE_EMAIL. Com isto, o cadastro que "
                    + "tem o e-mail recebe os campos preenchidos, e nenhum outro é criado";

    private ClientDtos() {}

    @Schema(name = "CreateClientRequest")
    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @Cpf String cpf,
            @Pattern(regexp = PhoneFormat.PERSON_REGEX, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @Pattern(regexp = PhoneFormat.PERSON_REGEX, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String whatsapp,
            @Email @Size(max = 254) String email,
            @Past LocalDate birthDate,
            @Valid Address address,
            @Size(max = 2000) String preferences,
            @Size(max = 2000) @Schema(description = "Não registre dados de saúde") String notes,
            @Schema(description = "Se aceitou receber avisos pelo WhatsApp") boolean whatsappNotices,
            @Schema(description = DUPLICATE_PHONE_HELP) boolean allowDuplicatePhone,
            @Schema(description = UPDATE_EXISTING_HELP) boolean updateExisting) {}

    @Schema(
            name = "UpdateClientRequest",
            description = "Campos ausentes ficam como estão. Texto vazio remove o valor de um campo opcional")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Cpf String cpf,
            @Pattern(regexp = PhoneFormat.PERSON_REGEX_OR_EMPTY, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @Pattern(regexp = PhoneFormat.PERSON_REGEX_OR_EMPTY, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String whatsapp,
            @Email @Size(max = 254) String email,
            @Pattern(regexp = "|\\d{4}-\\d{2}-\\d{2}", message = "deve ser uma data, como 1990-05-20")
                    @Schema(description = "Data no formato AAAA-MM-DD")
                    String birthDate,
            @Valid @Schema(description = "Substitui o endereço inteiro") Address address,
            @Size(max = 2000) String preferences,
            @Size(max = 2000) @Schema(description = "Não registre dados de saúde") String notes,
            @Schema(description = "Se aceitou receber avisos pelo WhatsApp") Boolean whatsappNotices,
            Boolean active,
            @Schema(description = DUPLICATE_PHONE_HELP) boolean allowDuplicatePhone) {}

    @Schema(name = "ClientSummary")
    public record Summary(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String phone,
            String whatsapp,
            String email,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active) {}

    @Schema(name = "Client")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(description = "Só os números") String cpf,
            String phone,
            String whatsapp,
            String email,
            LocalDate birthDate,
            Address address,
            String preferences,
            String notes,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Se aceitou receber avisos pelo WhatsApp")
                    boolean whatsappNotices,
            @Schema(description = "Quando a pessoa excluiu a conta do aplicativo e pediu a exclusão dos dados")
                    Instant deletionRequestedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}
}
