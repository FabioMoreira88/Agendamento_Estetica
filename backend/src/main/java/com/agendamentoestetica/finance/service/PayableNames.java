package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.finance.entity.Payable;
import com.agendamentoestetica.finance.repository.PayableRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Descrição das contas a pagar na auditoria. */
@Component
public class PayableNames implements EntityNames {

    private final PayableRepository payables;

    public PayableNames(PayableRepository payables) {
        this.payables = payables;
    }

    @Override
    public String entityType() {
        return PayableService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return payables.findAllById(ids).stream()
                .collect(Collectors.toMap(Payable::getId, Payable::getDescription));
    }
}
