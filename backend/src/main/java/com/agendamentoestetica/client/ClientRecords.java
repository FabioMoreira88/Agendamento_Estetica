package com.agendamentoestetica.client;

import java.util.UUID;

/**
 * Cada módulo que guarda dados de um cliente implementa esta interface. Um cadastro sem nenhum registro pode ter os
 * dados pessoais apagados quando a pessoa exclui a conta.
 */
public interface ClientRecords {

    boolean has(UUID clientId);
}
