package com.agendamentoestetica.whatsapp;

import java.util.UUID;

/** Uma mensagem chegou ao aparelho. Pode ser publicado mais de uma vez para a mesma. */
public record MessageDelivered(UUID id) {}
