package com.agendamentoestetica.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Consulta de serviços para os demais módulos. Não confere permissões. */
public interface ServiceCatalog {

    /** Os serviços encontrados, por nome. Ids desconhecidos são ignorados. */
    List<ServiceSummary> findByIds(Collection<UUID> ids);
}
