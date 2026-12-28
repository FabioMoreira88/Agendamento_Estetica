package com.agendamentoestetica.professional.dto;

import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.enums.ProfessionalBond;
import com.agendamentoestetica.shared.PhoneFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ProfessionalDtos {

    private ProfessionalDtos() {}

    @Schema(name = "CreateProfessionalRequest")
    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @Pattern(regexp = PhoneFormat.PERSON_REGEX, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @Email @Size(max = 254) String email,
            @Size(max = 300) String specialties,
            @NotNull @Schema(description = "Decide quando a comissão é devida") ProfessionalBond bond,
            @Schema(description = "Usuário com que a pessoa entra no sistema") UUID userId,
            @NotEmpty Set<@NotNull UUID> unitIds,
            @Size(max = 500) Set<@NotNull UUID> serviceIds) {}

    @Schema(name = "UpdateProfessionalRequest", description = "Campos ausentes ficam como estão")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Schema(description = "Texto vazio remove o telefone")
                    @Pattern(regexp = PhoneFormat.PERSON_REGEX_OR_EMPTY, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @Email @Size(max = 254) @Schema(description = "Texto vazio remove o e-mail") String email,
            @Size(max = 300) @Schema(description = "Texto vazio remove as especialidades") String specialties,
            AccountLink account,
            @Schema(description = "Vale para os próximos atendimentos concluídos") ProfessionalBond bond,
            @Size(min = 1) @Schema(description = "Substitui a lista inteira. Sair de uma unidade apaga os horários nela")
                    Set<@NotNull UUID> unitIds,
            @Size(max = 500) @Schema(description = "Substitui a lista inteira") Set<@NotNull UUID> serviceIds,
            Boolean active) {}

    @Schema(description = "Substitui o vínculo com o usuário. Sem userId, remove o vínculo")
    public record AccountLink(UUID userId) {}

    @Schema(name = "UpdateScheduleRequest")
    public record ScheduleRequest(
            @NotNull @Schema(description = "Versão do profissional lida antes da edição") Long version,
            @NotNull UUID unitId,
            @NotNull @Size(max = 50) @Schema(description = "Substitui todos os horários nesta unidade")
                    List<@Valid @NotNull PeriodRequest> periods) {}

    @Schema(name = "WorkPeriodRequest")
    public record PeriodRequest(
            @NotNull DayOfWeek day,
            @NotNull @Schema(type = "string", format = "time", example = "09:00") LocalTime startsAt,
            @NotNull @Schema(type = "string", format = "time", example = "18:00") LocalTime endsAt) {}

    @Schema(name = "WorkPeriod", description = "Horário local da unidade, repetido toda semana")
    public record PeriodResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID unitId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DayOfWeek day,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", example = "09:00") String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", example = "18:00") String endsAt) {}

    @Schema(name = "Professional")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(description = "Só para quem edita profissionais") String phone,
            @Schema(description = "Só para quem edita profissionais") String email,
            String specialties,
            @Schema(description = "Só para quem edita profissionais") UserSummary user,
            @Schema(description = "Só para quem edita profissionais") ProfessionalBond bond,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<UnitSummary> units,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ServiceSummary> services,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PeriodResponse> schedule,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Se você pode editar o cadastro. Os horários dependem só da unidade")
                    boolean editable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(description = "Só na resposta desta mudança: agendamentos futuros atingidos, que continuam marcados")
                    Long affectedAppointments) {

        public Response withAffected(long appointments) {
            return new Response(
                    id, name, phone, email, specialties, user, bond, units, services, schedule, active, editable,
                    version, appointments);
        }
    }
}
