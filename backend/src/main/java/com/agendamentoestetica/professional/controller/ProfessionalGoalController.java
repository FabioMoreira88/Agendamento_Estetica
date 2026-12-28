package com.agendamentoestetica.professional.controller;

import com.agendamentoestetica.professional.dto.GoalDtos;
import com.agendamentoestetica.professional.service.ProfessionalGoalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas em {@link ProfessionalGoalService}. */
@RestController
@RequestMapping("/api/v1/professionals/{id}/goal")
@Tag(name = "Profissionais")
public class ProfessionalGoalController {

    private final ProfessionalGoalService goals;

    public ProfessionalGoalController(ProfessionalGoalService goals) {
        this.goals = goals;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "changeProfessionalGoal",
            summary = "Definir a meta mensal em uma unidade",
            description = "Vale do mês escolhido em diante, até a próxima mudança")
    public void change(@PathVariable UUID id, @Valid @RequestBody GoalDtos.ChangeRequest request) {
        goals.change(id, request);
    }
}
