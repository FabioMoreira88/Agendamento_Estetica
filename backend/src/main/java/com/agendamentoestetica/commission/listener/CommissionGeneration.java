package com.agendamentoestetica.commission.listener;

import com.agendamentoestetica.commission.service.CommissionCalculation;
import com.agendamentoestetica.sales.ChargedSales;
import com.agendamentoestetica.sales.SaleChanged;
import com.agendamentoestetica.scheduling.AppointmentCompleted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** A conta fica travada nos dois casos, para que um pagamento durante a conclusão não se perca. */
@Component
public class CommissionGeneration {

    private final ChargedSales sales;
    private final CommissionCalculation calculation;

    public CommissionGeneration(ChargedSales sales, CommissionCalculation calculation) {
        this.sales = sales;
        this.calculation = calculation;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(AppointmentCompleted completed) {
        sales.findByAppointmentForChange(completed.appointmentId())
                .ifPresent(sale -> calculation.generate(sale, completed.startsAt()));
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(SaleChanged changed) {
        calculation.update(changed.sale());
    }
}
