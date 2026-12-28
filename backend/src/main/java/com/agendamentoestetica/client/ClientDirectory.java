package com.agendamentoestetica.client;

import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Consulta de clientes para os demais módulos. Não confere permissões. */
public interface ClientDirectory {

    /** Os clientes encontrados. Ids desconhecidos são ignorados. */
    List<ClientSummary> findByIds(Collection<UUID> ids);

    /** Procura entre estes clientes só pelo nome, em ordem de nome. */
    PageResponse<ClientSummary> searchByName(Collection<UUID> ids, String name, int page, int size);

    /** Os cadastros que uma conta do aplicativo alcança. Vazio quando a pessoa não é cliente. */
    Optional<AccountClients> findByAccount(UUID userId);

    /** A conta do aplicativo que alcança o cadastro. Vazio quando o cliente não tem uma. */
    Optional<UUID> findAccount(UUID clientId);

    /** Os cadastros de quem chama. Recusa quem não é cliente. */
    default AccountClients requireOwn() {
        return findByAccount(CurrentUser.requireClient())
                .orElseThrow(() -> ApiException.notFound("Cadastro não encontrado."));
    }

    /** @param mainId o que recebe os próximos agendamentos, também presente em {@code ids} */
    record AccountClients(UUID mainId, Set<UUID> ids) {}

    /** Se vale hoje o consentimento do cliente para guardar dados de saúde. */
    boolean allowsHealthData(UUID clientId);
}
