package com.agendamentoestetica.whatsapp;

import com.agendamentoestetica.whatsapp.enums.WhatsAppResult;
import java.util.UUID;

/** Uma mensagem aceita não pôde ser entregue. Pode ser publicado mais de uma vez para a mesma. */
public record MessageFailed(UUID id, WhatsAppResult result) {}
