package com.agendamentoestetica.organization;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Consulta de unidades para os demais módulos. Não confere permissões. */
public interface UnitDirectory {

    /** As unidades encontradas, por nome. Ids desconhecidos são ignorados. */
    List<UnitSummary> findByIds(Collection<UUID> ids);

    /** Todas as unidades, inclusive as desativadas, por nome. */
    List<UnitSummary> findAll();

    /** Todas as unidades ativas, por nome. */
    List<UnitSummary> findActive();

    /** Telefone e endereço de cada unidade encontrada. */
    List<UnitContact> findContacts(Collection<UUID> ids);
}
