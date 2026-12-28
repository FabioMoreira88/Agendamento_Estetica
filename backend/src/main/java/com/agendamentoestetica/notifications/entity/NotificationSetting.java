package com.agendamentoestetica.notifications.entity;

import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.notifications.enums.NotificationType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** O que uma unidade avisa e com quanta antecedência. */
@Entity
public class NotificationSetting {

    public static final int DEFAULT_REMINDER_HOURS = 24;
    public static final int DEFAULT_PACKAGE_DAYS = 7;

    @Id
    private UUID unitId;

    private boolean appEnabled;

    private boolean emailEnabled;

    private boolean whatsappEnabled;

    private int reminderHours = DEFAULT_REMINDER_HOURS;

    private int packageDays = DEFAULT_PACKAGE_DAYS;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "notification_setting_disabled_type", joinColumns = @JoinColumn(name = "unit_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, columnDefinition = "varchar")
    private Set<NotificationType> disabledTypes = new HashSet<>();

    protected NotificationSetting() {}

    /** Os valores iniciais. O envio só começa quando alguém liga um canal. */
    public NotificationSetting(UUID unitId) {
        this.unitId = unitId;
    }

    public void update(
            boolean appEnabled,
            boolean emailEnabled,
            boolean whatsappEnabled,
            int reminderHours,
            int packageDays,
            Set<NotificationType> disabledTypes) {
        this.appEnabled = appEnabled;
        this.emailEnabled = emailEnabled;
        this.whatsappEnabled = whatsappEnabled;
        this.reminderHours = reminderHours;
        this.packageDays = packageDays;
        this.disabledTypes.retainAll(disabledTypes);
        this.disabledTypes.addAll(disabledTypes);
    }

    public boolean sends(NotificationType type) {
        return !disabledTypes.contains(type);
    }

    public UUID getUnitId() {
        return unitId;
    }

    public boolean isEnabled(Channel channel) {
        return switch (channel) {
            case APP -> appEnabled;
            case EMAIL -> emailEnabled;
            case WHATSAPP -> whatsappEnabled;
        };
    }

    public int getReminderHours() {
        return reminderHours;
    }

    public int getPackageDays() {
        return packageDays;
    }

    public Set<NotificationType> getDisabledTypes() {
        return Set.copyOf(disabledTypes);
    }
}
