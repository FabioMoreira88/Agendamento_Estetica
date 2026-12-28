package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.sales.ChargedSale;
import com.agendamentoestetica.sales.ChargedSales;
import com.agendamentoestetica.sales.mapper.SaleMapper;
import com.agendamentoestetica.sales.repository.SaleRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChargedSalesService implements ChargedSales {

    private final SaleRepository sales;

    public ChargedSalesService(SaleRepository sales) {
        this.sales = sales;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<ChargedSale> findByAppointmentForChange(UUID appointmentId) {
        return sales.findByAppointmentForChange(appointmentId).map(SaleMapper::toCharged);
    }
}
