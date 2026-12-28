package com.agendamentoestetica.scheduling.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** O que o cliente pode marcar sozinho em uma unidade. */
@Entity
public class OnlineBookingSetting {

    private static final int DEFAULT_LEAD_HOURS = 2;
    private static final int DEFAULT_DAYS_AHEAD = 60;

    @Id
    private UUID unitId;

    private boolean enabled = true;

    private int leadHours = DEFAULT_LEAD_HOURS;

    private int daysAhead = DEFAULT_DAYS_AHEAD;

    protected OnlineBookingSetting() {}

    /** Os valores iniciais, que valem até a gerência mudar. */
    public OnlineBookingSetting(UUID unitId) {
        this.unitId = unitId;
    }

    public void update(boolean enabled, int leadHours, int daysAhead) {
        this.enabled = enabled;
        this.leadHours = leadHours;
        this.daysAhead = daysAhead;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getLeadHours() {
        return leadHours;
    }

    public int getDaysAhead() {
        return daysAhead;
    }
}
