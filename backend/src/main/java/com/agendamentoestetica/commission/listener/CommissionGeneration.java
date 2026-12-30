package com.agendamentoestetica.commission.listener;

import com.agendamentoestetica.commission.service.CommissionCalculation;
import com.agendamentoestetica.organization.CompanySettings;
import com.agendamentoestetica.packages.PackageSessions;
import com.agendamentoestetica.packages.SessionsChanged;
import com.agendamentoestetica.sales.ChargedSales;
import com.agendamentoestetica.sales.SaleChanged;
import com.agendamentoestetica.scheduling.AppointmentCompleted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sem comissão na empresa, um atendimento concluído não gera nada. As que já existem seguem acompanhando a conta.
 *
 * <p>A conta fica travada em todos os casos, para que um pagamento durante a conclusão não se perca.
 */
@Component
public class CommissionGeneration {

    private final ChargedSales sales;
    private final PackageSessions sessions;
    private final CommissionCalculation calculation;
    private final CompanySettings company;

    public CommissionGeneration(
            ChargedSales sales,
            PackageSessions sessions,
            CommissionCalculation calculation,
            CompanySettings company) {
        this.sales = sales;
        this.sessions = sessions;
        this.calculation = calculation;
        this.company = company;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(AppointmentCompleted completed) {
        if (!company.hasCommissions()) {
            return;
        }
        sales.findByAppointmentForChange(completed.appointmentId())
                .ifPresent(sale -> calculation.generate(sale, completed.startsAt()));
        calculation.generate(sessions.findByAppointmentForChange(completed.appointmentId()), completed.startsAt());
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(SessionsChanged changed) {
        calculation.update(changed.sessions());
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(SaleChanged changed) {
        calculation.update(changed.sale());
    }
}
