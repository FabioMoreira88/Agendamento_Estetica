package com.agendamentoestetica.professional.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

public final class GoalDtos {

    private GoalDtos() {}

    @Schema(name = "ChangeGoalRequest", description = "Sem nenhum dos dois valores, encerra a meta")
    public record ChangeRequest(
            @NotNull UUID unitId,
            @NotNull
                    @Pattern(regexp = "20\\d{2}-(0[1-9]|1[0-2])", message = "deve ser um mês como 2027-01")
                    @Schema(example = "2027-01", description = "Primeiro mês em que ela vale. Não pode ter passado")
                    String month,
            @Positive @Digits(integer = 10, fraction = 2) @Schema(description = "Faturamento por mês")
                    BigDecimal revenue,
            @Positive @Max(10_000) @Schema(description = "Atendimentos por mês") Integer appointments) {}
}
