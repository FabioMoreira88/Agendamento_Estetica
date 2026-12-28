package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.finance.SupplierDirectory;
import com.agendamentoestetica.finance.SupplierSummary;
import com.agendamentoestetica.finance.repository.SupplierRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierDirectoryService implements SupplierDirectory {

    private final SupplierRepository suppliers;

    public SupplierDirectoryService(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierSummary> findByIds(Collection<UUID> ids) {
        return suppliers.findAllById(ids).stream()
                .map(supplier -> new SupplierSummary(supplier.getId(), supplier.getName(), supplier.isActive()))
                .toList();
    }
}
