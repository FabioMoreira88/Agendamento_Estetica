package com.agendamentoestetica.sales.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** Antecedência, em horas, para o cliente de uma unidade cancelar sem perder o sinal. */
@Entity
class DepositPolicy {

    static final int DEFAULT_NOTICE_HOURS = 24;

    @Id
    private UUID unitId;

    private int noticeHours;

    protected DepositPolicy() {}

    DepositPolicy(UUID unitId, int noticeHours) {
        this.unitId = unitId;
        this.noticeHours = noticeHours;
    }

    UUID getUnitId() {
        return unitId;
    }

    int getNoticeHours() {
        return noticeHours;
    }
}
