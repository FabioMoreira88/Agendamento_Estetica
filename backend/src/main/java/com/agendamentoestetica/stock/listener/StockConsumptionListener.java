package com.agendamentoestetica.stock.listener;

import com.agendamentoestetica.scheduling.AppointmentCompleted;
import com.agendamentoestetica.stock.service.StockConsumptionService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StockConsumptionListener {

    private final StockConsumptionService consumption;

    public StockConsumptionListener(StockConsumptionService consumption) {
        this.consumption = consumption;
    }

    @EventListener
    void consume(AppointmentCompleted event) {
        consumption.consume(event.appointmentId(), event.unitId());
    }
}
