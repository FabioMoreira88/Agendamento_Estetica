package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.notifications.dto.NewNotification;
import com.agendamentoestetica.notifications.entity.NotificationSetting;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.repository.NotificationRepository;
import com.agendamentoestetica.notifications.repository.NotificationSettingRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.PackageLedger;
import com.agendamentoestetica.packages.PackageLedger.ExpiringPackage;
import com.agendamentoestetica.sales.SalesLedger;
import com.agendamentoestetica.sales.SalesLedger.UnpaidSale;
import com.agendamentoestetica.scheduling.BookedAppointments;
import com.agendamentoestetica.scheduling.BookedAppointments.BookedAppointment;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria os avisos que dependem da passagem do tempo. Pode rodar quantas vezes for: cada aviso só é criado uma vez. */
@Service
public class NotificationPlanner {

    /** O ajuste ao horário permitido adianta o lembrete em até 12 horas. */
    private static final Duration LONGEST_ADVANCE = Duration.ofHours(12);

    /** Recupera os dias em que o servidor ficou parado, sem cobrar dívidas antigas. */
    private static final int DAYS_TO_CATCH_UP = 7;

    private static final Set<NotificationType> TELLS_THE_TIME =
            EnumSet.of(NotificationType.APPOINTMENT_BOOKED, NotificationType.APPOINTMENT_RESCHEDULED);

    private final NotificationWriter writer;
    private final NotificationRepository notifications;
    private final NotificationSettingRepository settings;
    private final UnitDirectory units;
    private final BookedAppointments appointments;
    private final SalesLedger sales;
    private final PackageLedger packages;

    public NotificationPlanner(
            NotificationWriter writer,
            NotificationRepository notifications,
            NotificationSettingRepository settings,
            UnitDirectory units,
            BookedAppointments appointments,
            SalesLedger sales,
            PackageLedger packages) {
        this.writer = writer;
        this.notifications = notifications;
        this.settings = settings;
        this.units = units;
        this.appointments = appointments;
        this.sales = sales;
        this.packages = packages;
    }

    @Transactional
    public void plan(UUID unitId, Instant now) {
        UnitSummary unit = units.findByIds(List.of(unitId)).getFirst();
        ZoneId zone = ZoneId.of(unit.timeZone());
        if (!ContactHours.allow(now, zone)) {
            return;
        }
        NotificationSetting setting =
                settings.findById(unitId).orElseGet(() -> new NotificationSetting(unitId));
        remind(unit, zone, setting.getReminderHours(), now);
        askForPayment(unit, zone, now);
        warnAboutPackages(unit, zone, setting.getPackageDays(), now);
    }

    private void remind(UnitSummary unit, ZoneId zone, int hoursBefore, Instant now) {
        Instant until = now.plus(Duration.ofHours(hoursBefore)).plus(LONGEST_ADVANCE);
        for (BookedAppointment appointment : appointments.findUpcoming(unit.id(), now, until)) {
            Instant due = ContactHours.reminderTime(appointment.startsAt(), hoursBefore, zone);
            // Quem marcou ou remarcou em cima da hora acabou de receber o horário.
            if (now.isBefore(due)
                    || !notifications.findNotified(appointment.id(), TELLS_THE_TIME, due).isEmpty()) {
                continue;
            }
            writer.write(new NewNotification(
                    unit.id(),
                    appointment.clientId(),
                    NotificationType.APPOINTMENT_REMINDER,
                    appointment.id(),
                    appointment.startsAt().toString(),
                    "Lembrete do seu horário",
                    "Seu horário na unidade %s é %s."
                            .formatted(unit.name(), NotificationTexts.moment(appointment.startsAt(), zone)),
                    appointment.startsAt()));
        }
    }

    /** Avisa uma vez, a partir do dia seguinte ao da conta, porque muitos pagam na saída. */
    private void askForPayment(UnitSummary unit, ZoneId zone, Instant now) {
        LocalDate today = now.atZone(zone).toLocalDate();
        Instant from = today.minusDays(DAYS_TO_CATCH_UP).atStartOfDay(zone).toInstant();
        Instant until = today.atStartOfDay(zone).toInstant();
        for (UnpaidSale sale : sales.findUnpaid(unit.id(), from, until)) {
            writer.write(new NewNotification(
                    unit.id(),
                    sale.clientId(),
                    NotificationType.PAYMENT_PENDING,
                    sale.id(),
                    "",
                    "Pagamento pendente",
                    "Falta pagar %s da sua conta de %s na unidade %s."
                            .formatted(
                                    NotificationTexts.money(sale.balance()),
                                    NotificationTexts.day(
                                            sale.openedAt().atZone(zone).toLocalDate()),
                                    unit.name()),
                    null));
        }
    }

    private void warnAboutPackages(UnitSummary unit, ZoneId zone, int daysBefore, Instant now) {
        LocalDate today = now.atZone(zone).toLocalDate();
        for (ExpiringPackage expiring : packages.findExpiring(unit.id(), today, today.plusDays(daysBefore))) {
            writer.write(new NewNotification(
                    unit.id(),
                    expiring.clientId(),
                    NotificationType.PACKAGE_EXPIRING,
                    expiring.id(),
                    expiring.expiresOn().toString(),
                    "Seu pacote está perto de vencer",
                    "Seu pacote da unidade %s vale até %s e ainda tem %s."
                            .formatted(
                                    unit.name(),
                                    NotificationTexts.day(expiring.expiresOn()),
                                    expiring.remaining() == 1 ? "1 sessão" : expiring.remaining() + " sessões"),
                    expiring.expiresOn().plusDays(1).atStartOfDay(zone).toInstant()));
        }
    }
}
