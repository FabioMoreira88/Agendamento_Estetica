package com.agendamentoestetica.client;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Consulta de clientes para os demais módulos. Não confere permissões. */
public interface ClientDirectory {

    /** Os clientes encontrados. Ids desconhecidos são ignorados. */
    List<ClientSummary> findByIds(Collection<UUID> ids);

    /** Se vale hoje o consentimento do cliente para guardar dados de saúde. */
    boolean allowsHealthData(UUID clientId);
}
