package com.agendamentoestetica.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Consulta de serviços, salas e equipamentos para os demais módulos. Não confere permissões. */
public interface ServiceCatalog {

    /** Os serviços encontrados, por nome. Ids desconhecidos são ignorados. */
    List<ServiceSummary> findByIds(Collection<UUID> ids);

    /** Os serviços encontrados, com o que a agenda precisa. */
    List<BookableService> findBookable(Collection<UUID> ids);

    /** Os serviços ativos que o cliente pode marcar pelo aplicativo, por nome. */
    List<OnlineService> findOnline();

    /** A comissão cadastrada em cada serviço encontrado. */
    List<ServiceCommission> findCommissions(Collection<UUID> ids);

    /** Nome de cada categoria encontrada. */
    Map<UUID, String> findCategoryNames(Collection<UUID> ids);

    /** Salas e equipamentos ativos de uma unidade, por nome. */
    List<ResourceSummary> findActiveResources(UUID unitId);

    /** Salas e equipamentos encontrados, inclusive os desativados. */
    List<ResourceSummary> findResourcesByIds(Collection<UUID> ids);
}
