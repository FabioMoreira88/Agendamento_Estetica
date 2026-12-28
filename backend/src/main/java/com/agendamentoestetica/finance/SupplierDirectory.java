package com.agendamentoestetica.finance;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Consulta de fornecedores para os demais módulos. Não confere permissões. */
public interface SupplierDirectory {

    /** Os fornecedores encontrados. Ids desconhecidos são ignorados. */
    List<SupplierSummary> findByIds(Collection<UUID> ids);
}
