package com.agendamentoestetica.client;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Consulta de clientes para os demais módulos. Não confere permissões. */
public interface ClientDirectory {

    /** Os clientes encontrados. Ids desconhecidos são ignorados. */
    List<ClientSummary> findByIds(Collection<UUID> ids);

    /** Os cadastros que uma conta do aplicativo alcança. Vazio quando a pessoa não é cliente. */
    Optional<AccountClients> findByAccount(UUID userId);

    /** @param mainId o que recebe os próximos agendamentos, também presente em {@code ids} */
    record AccountClients(UUID mainId, Set<UUID> ids) {}

    /** Se vale hoje o consentimento do cliente para guardar dados de saúde. */
    boolean allowsHealthData(UUID clientId);
}
