package com.agendamentoestetica.notifications.config;

import com.agendamentoestetica.notifications.service.DeliveryDispatcher;
import com.agendamentoestetica.notifications.service.NotificationPlanner;
import com.agendamentoestetica.organization.UnitDirectory;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Nos testes fica desligado, e cada um chama o que precisa. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.notifications.scheduled", matchIfMissing = true)
public class NotificationSchedule {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationSchedule.class);
    private static final int BATCH = 100;

    private final NotificationPlanner planner;
    private final DeliveryDispatcher dispatcher;
    private final UnitDirectory units;

    public NotificationSchedule(NotificationPlanner planner, DeliveryDispatcher dispatcher, UnitDirectory units) {
        this.planner = planner;
        this.dispatcher = dispatcher;
        this.units = units;
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT30S")
    public void plan() {
        units.findActive().forEach(unit -> {
            try {
                planner.plan(unit.id(), Instant.now());
            } catch (RuntimeException ex) {
                // Uma unidade com problema não deixa as outras sem avisos.
                LOG.error("Não foi possível criar os avisos da unidade {}", unit.id(), ex);
            }
        });
    }

    @Scheduled(fixedDelayString = "PT10S", initialDelayString = "PT10S")
    public void dispatch() {
        dispatcher.dispatch(BATCH);
    }
}
