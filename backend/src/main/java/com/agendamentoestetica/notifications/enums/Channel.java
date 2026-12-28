package com.agendamentoestetica.notifications.enums;

/** Por onde um aviso sai, do preferido ao último. Cada aviso sai por um só, e o seguinte entra quando ele falha. */
public enum Channel {
    /** Aviso no celular de quem instalou o aplicativo. */
    APP,
    WHATSAPP,
    EMAIL
}
