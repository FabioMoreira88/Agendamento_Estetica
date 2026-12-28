package com.agendamentoestetica.notifications.listener;

import com.agendamentoestetica.notifications.dto.NewNotification;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.service.NotificationTexts;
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
        String place = "na unidade " + unit.name();
        String when = NotificationTexts.moment(scheduled.startsAt(), ZoneId.of(unit.timeZone()));
        NotificationType type =
                switch (scheduled.change()) {
                    case BOOKED -> NotificationType.APPOINTMENT_BOOKED;
                    case CONFIRMED -> NotificationType.APPOINTMENT_CONFIRMED;
                    case RESCHEDULED -> NotificationType.APPOINTMENT_RESCHEDULED;
                };
        String title =
                switch (scheduled.change()) {
                    case BOOKED -> "Horário marcado";
                    case CONFIRMED -> "Horário confirmado";
                    case RESCHEDULED -> "Horário alterado";
                };
        String body =
                switch (scheduled.change()) {
                    case BOOKED -> "Seu horário %s foi marcado para %s.".formatted(place, when);
                    case CONFIRMED -> "Seu horário %s está confirmado para %s.".formatted(place, when);
                    case RESCHEDULED -> "Seu horário %s mudou para %s.".formatted(place, when);
                };
        writer.write(new NewNotification(
                scheduled.unitId(),
                scheduled.clientId(),
                type,
                scheduled.appointmentId(),
                Long.toString(scheduled.version()),
                title,
                body,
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
                "Horário cancelado",
                "Seu horário de %s na unidade %s foi cancelado."
                        .formatted(
                                NotificationTexts.moment(released.startsAt(), ZoneId.of(unit.timeZone())),
                                unit.name()),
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
                deposit ? "Sinal recebido" : "Pagamento recebido",
                "A unidade %s recebeu %s de %s."
                        .formatted(
                                unit(moved.unitId()).name(),
                                deposit ? "seu sinal" : "seu pagamento",
                                NotificationTexts.money(moved.amount())),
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
