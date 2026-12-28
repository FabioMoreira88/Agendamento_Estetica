package com.agendamentoestetica.client;

/** O que o próprio cliente pede sobre como falar com ele. */
public interface ClientContacts {

    /** Para de avisar pelo WhatsApp todos os cadastros deste número. */
    void refuseWhatsapp(String number);
}
