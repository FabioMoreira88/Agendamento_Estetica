package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.finance.entity.Supplier;
import com.agendamentoestetica.finance.repository.SupplierRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class SupplierNames implements EntityNames {

    private final SupplierRepository suppliers;

    public SupplierNames(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    @Override
    public String entityType() {
        return SupplierService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return suppliers.findAllById(ids).stream().collect(Collectors.toMap(Supplier::getId, Supplier::getName));
    }
}
