package com.agendamentoestetica.identity;

import java.util.UUID;

/**
 * Uma pessoa pediu a exclusão da própria conta. É publicado dentro da transação e antes da exclusão, então quem escuta
 * pode recusá-la com uma exceção.
 */
public record AccountClosing(UUID userId) {}
