package com.agendamentoestetica.organization.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Configurações da empresa inteira. A única linha é criada junto com a tabela. */
@Entity
public class CompanySetting {

    public static final short ID = 1;

    @Id
    private short id;

    private boolean commissionsEnabled;

    protected CompanySetting() {}

    public boolean hasCommissions() {
        return commissionsEnabled;
    }

    public void setCommissionsEnabled(boolean commissionsEnabled) {
        this.commissionsEnabled = commissionsEnabled;
    }
}
