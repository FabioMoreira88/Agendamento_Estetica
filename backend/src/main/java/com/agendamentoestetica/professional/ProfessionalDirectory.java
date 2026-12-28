package com.agendamentoestetica.professional;

import com.agendamentoestetica.professional.enums.ProfessionalBond;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Consulta de profissionais para os demais módulos. Não confere permissões. */
public interface ProfessionalDirectory {

    /** Nome de cada profissional encontrado, inclusive dos desativados. */
    Map<UUID, String> findNames(Collection<UUID> ids);

    /** Vínculo de cada profissional encontrado. */
    Map<UUID, ProfessionalBond> findBonds(Collection<UUID> ids);

    /** Profissional ligado a um usuário. */
    Optional<UUID> findByUser(UUID userId);

    /** Profissionais ativos de uma unidade, por nome. */
    List<BookableProfessional> findBookable(UUID unitId);

    /** Bloqueios da unidade que tocam o período. */
    List<BlockedTime> findBlocks(UUID unitId, Instant from, Instant to);
}
