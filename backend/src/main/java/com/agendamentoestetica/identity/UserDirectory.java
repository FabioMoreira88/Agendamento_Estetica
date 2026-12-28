package com.agendamentoestetica.identity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Consulta de usuários para os demais módulos. */
public interface UserDirectory {

    /** Os usuários encontrados. Não confere permissões. */
    List<UserSummary> findByIds(Collection<UUID> ids);

    /** Usuário ativo da equipe, só quando quem faz a chamada pode vê-lo. */
    Optional<UserSummary> findVisibleStaff(UUID id);
}
