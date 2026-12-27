package com.agendamentoestetica.audit;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Cada módulo informa os nomes atuais dos registros que são dele, para a consulta da auditoria. O nome não é gravado
 * no registro, que nunca pode ser apagado.
 */
public interface EntityNames {

    String entityType();

    /** Ids desconhecidos ficam de fora do resultado. */
    Map<UUID, String> findNames(Collection<UUID> ids);
}
