package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.dto.OwnProfessionalDtos;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.shared.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O cadastro de profissional de quem está conectado. */
@Service
public class OwnProfessionalService {

    private final ProfessionalAccess access;
    private final UnitDirectory units;

    public OwnProfessionalService(ProfessionalAccess access, UnitDirectory units) {
        this.access = access;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public OwnProfessionalDtos.Response get() {
        Professional own = access.findOwn()
                .orElseThrow(() -> ApiException.notFound("Seu usuário não está ligado a um profissional."));
        return new OwnProfessionalDtos.Response(
                own.getId(),
                own.getName(),
                units.findByIds(own.getDetails().unitIds()).stream()
                        .filter(UnitSummary::active)
                        .toList());
    }
}
