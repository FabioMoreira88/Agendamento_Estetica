package com.agendamentoestetica.sales.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** Antecedência, em horas, para o cliente de uma unidade cancelar sem perder o sinal. */
@Entity
public class DepositPolicy {

    public static final int DEFAULT_NOTICE_HOURS = 24;

    @Id
    private UUID unitId;

    private int noticeHours;

    protected DepositPolicy() {}

    public DepositPolicy(UUID unitId, int noticeHours) {
        this.unitId = unitId;
        this.noticeHours = noticeHours;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public int getNoticeHours() {
        return noticeHours;
    }
}
