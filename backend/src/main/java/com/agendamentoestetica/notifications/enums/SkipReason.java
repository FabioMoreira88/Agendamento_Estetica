package com.agendamentoestetica.notifications.enums;

public enum SkipReason {
    CHANNEL_OFF,
    NO_ADDRESS,
    /** Outro aviso mais novo sobre o mesmo assunto tomou o lugar deste, ou o motivo dele deixou de existir. */
    SUPERSEDED,
    /** O momento em que o aviso fazia sentido passou. */
    EXPIRED
}
