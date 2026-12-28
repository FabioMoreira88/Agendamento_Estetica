package com.agendamentoestetica.notifications.listener;

import com.agendamentoestetica.notifications.dto.NewNotification;
import com.agendamentoestetica.notifications.enums.NotificationText;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.service.NotificationFormat;
import com.agendamentoestetica.notifications.service.NotificationWriter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.SaleChanged;
import com.agendamentoestetica.scheduling.AppointmentReleased;
import com.agendamentoestetica.scheduling.AppointmentScheduled;
import java.time.Instant;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Transforma o que acontece nos outros módulos em avisos ao cliente. */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class NotificationListener {

    private static final Set<NotificationType> ABOUT_THE_TIME = EnumSet.of(
            NotificationType.APPOINTMENT_BOOKED,
            NotificationType.APPOINTMENT_CONFIRMED,
            NotificationType.APPOINTMENT_RESCHEDULED,
            NotificationType.APPOINTMENT_REMINDER);

    private final NotificationWriter writer;
    private final UnitDirectory units;

    public NotificationListener(NotificationWriter writer, UnitDirectory units) {
        this.writer = writer;
        this.units = units;
    }

    @EventListener
    public void on(AppointmentScheduled scheduled) {
        writer.supersede(scheduled.appointmentId(), ABOUT_THE_TIME);
        if (!scheduled.startsAt().isAfter(Instant.now())) {
            return;
        }
        UnitSummary unit = unit(scheduled.unitId());
        NotificationType type =
                switch (scheduled.change()) {
                    case REQUESTED, BOOKED -> NotificationType.APPOINTMENT_BOOKED;
                    case CONFIRMED -> NotificationType.APPOINTMENT_CONFIRMED;
                    case RESCHEDULED -> NotificationType.APPOINTMENT_RESCHEDULED;
                };
        NotificationText text =
                switch (scheduled.change()) {
                    case REQUESTED -> NotificationText.REQUESTED;
                    case BOOKED -> NotificationText.BOOKED;
                    case CONFIRMED -> NotificationText.CONFIRMED;
                    case RESCHEDULED -> NotificationText.RESCHEDULED;
                };
        writer.write(new NewNotification(
                scheduled.unitId(),
                scheduled.clientId(),
                type,
                scheduled.appointmentId(),
                Long.toString(scheduled.version()),
                text,
                List.of(unit.name(), NotificationFormat.moment(scheduled.startsAt(), ZoneId.of(unit.timeZone()))),
                scheduled.startsAt()));
    }

    @EventListener
    public void on(AppointmentReleased released) {
        writer.supersede(released.appointmentId(), ABOUT_THE_TIME);
        if (released.cause() == AppointmentReleased.Cause.NO_SHOW
                || !released.startsAt().isAfter(Instant.now())) {
            return;
        }
        UnitSummary unit = unit(released.unitId());
        writer.write(new NewNotification(
                released.unitId(),
                released.clientId(),
                NotificationType.APPOINTMENT_CANCELLED,
                released.appointmentId(),
                "",
                NotificationText.CANCELLED,
                List.of(NotificationFormat.moment(released.startsAt(), ZoneId.of(unit.timeZone())), unit.name()),
                released.startsAt()));
    }

    /** Só dinheiro que entrou. Estornos e devoluções são combinados na recepção. */
    @EventListener
    public void on(MoneyMoved moved) {
        boolean deposit = moved.cause() == MoneyMoved.Cause.DEPOSIT;
        if (!deposit && moved.cause() != MoneyMoved.Cause.SALE_PAYMENT) {
            return;
        }
        writer.write(new NewNotification(
                moved.unitId(),
                moved.clientId(),
                NotificationType.PAYMENT_RECEIVED,
                moved.sourceId(),
                "",
                deposit ? NotificationText.DEPOSIT_RECEIVED : NotificationText.PAYMENT_RECEIVED,
                List.of(unit(moved.unitId()).name(), NotificationFormat.money(moved.amount())),
                null));
    }

    @EventListener
    public void on(SaleChanged changed) {
        if (changed.sale().paid().compareTo(changed.sale().total()) >= 0) {
            writer.supersede(changed.sale().id(), EnumSet.of(NotificationType.PAYMENT_PENDING));
        }
    }

    private UnitSummary unit(UUID id) {
        return units.findByIds(List.of(id)).getFirst();
    }
}
