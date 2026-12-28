package com.agendamentoestetica.identity;

import java.util.UUID;

/**
 * Uma pessoa criou a própria conta e confirmou o e-mail. É publicado dentro da transação: se quem escuta falhar, a
 * conta também não é criada.
 */
public record ClientSignedUp(UUID userId, String name, String email, String phone) {

    @Override
    public String toString() {
        return "ClientSignedUp[userId=" + userId + "]";
    }
}
