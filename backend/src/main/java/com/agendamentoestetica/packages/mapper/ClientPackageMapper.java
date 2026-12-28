package com.agendamentoestetica.packages.mapper;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.dto.ClientPackageDtos;
import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.entity.PackageExtension;
import com.agendamentoestetica.packages.entity.PackageItem;
import com.agendamentoestetica.packages.entity.PackageSession;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.sales.ChargedSale;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Busca os nomes e as contas de todos de uma vez, para não consultar o banco a cada pacote. */
@Component
public class ClientPackageMapper {

    private final UnitDirectory units;
    private final ClientDirectory clients;
    private final ProfessionalDirectory professionals;
    private final UserDirectory users;

    public ClientPackageMapper(
            UnitDirectory units, ClientDirectory clients, ProfessionalDirectory professionals, UserDirectory users) {
        this.units = units;
        this.clients = clients;
        this.professionals = professionals;
        this.users = users;
    }

    /** @param sales a conta de cada pacote */
    public Map<UUID, ClientPackageDtos.Response> toResponses(List<ClientPackage> packages, List<ChargedSale> sales) {
        Map<UUID, ChargedSale> salesById =
                sales.stream().collect(Collectors.toMap(ChargedSale::packageId, Function.identity()));
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(packages.stream().map(ClientPackage::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> clientNames = clients
                .findByIds(packages.stream().map(ClientPackage::getClientId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        return packages.stream()
                .collect(Collectors.toMap(ClientPackage::getId, sold -> {
                    UnitSummary unit = unitsById.get(sold.getUnitId());
                    ChargedSale sale = salesById.get(sold.getId());
                    return new ClientPackageDtos.Response(
                            sold.getId(),
                            unit,
                            new ClientPackageDtos.ClientResponse(
                                    sold.getClientId(), clientNames.get(sold.getClientId())),
                            sold.getTemplateId(),
                            sold.getName(),
                            sold.getStatus(LocalDate.now(ZoneId.of(unit.timeZone()))),
                            sold.getSoldOn(),
                            sold.getExpiresOn(),
                            sold.getItems().stream()
                                    .map(item -> new ClientPackageDtos.ItemResponse(
                                            item.getServiceId(),
                                            item.getDescription(),
                                            item.getSessions(),
                                            item.getUsed(),
                                            item.getRemaining()))
                                    .toList(),
                            sold.getRemaining(),
                            sale.id(),
                            sale.total(),
                            sale.paid(),
                            sale.total().subtract(sale.paid()),
                            sold.getVersion());
                }));
    }

    /** @param preview nulo se o pacote não pode ser cancelado */
    public ClientPackageDtos.DetailsResponse toDetails(
            ClientPackage sold,
            ChargedSale sale,
            List<PackageSession> sessions,
            ClientPackageDtos.CancellationPreview preview) {
        Set<UUID> actors =
                sold.getExtensions().stream().map(PackageExtension::getExtendedBy).collect(Collectors.toSet());
        actors.add(sold.getSoldBy());
        if (sold.getCancelledBy() != null) {
            actors.add(sold.getCancelledBy());
        }
        Map<UUID, String> userNames =
                users.findByIds(actors).stream().collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        Map<UUID, String> professionalNames = professionals.findNames(
                sessions.stream().map(PackageSession::getProfessionalId).collect(Collectors.toSet()));
        Map<UUID, String> unitNames =
                units.findByIds(sessions.stream().map(PackageSession::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, UnitSummary::name));
        Map<UUID, String> descriptions =
                sold.getItems().stream().collect(Collectors.toMap(PackageItem::getId, PackageItem::getDescription));
        return new ClientPackageDtos.DetailsResponse(
                toResponses(List.of(sold), List.of(sale)).get(sold.getId()),
                userNames.get(sold.getSoldBy()),
                sessions.stream()
                        .map(session -> new ClientPackageDtos.SessionResponse(
                                session.getId(),
                                session.getAppointmentId(),
                                descriptions.get(session.getItemId()),
                                session.getNumber(),
                                professionalNames.get(session.getProfessionalId()),
                                unitNames.get(session.getUnitId()),
                                session.getUsedOn(),
                                session.getValue()))
                        .toList(),
                sold.getExtensions().stream()
                        .map(extension -> new ClientPackageDtos.ExtensionResponse(
                                extension.getFromDay(),
                                extension.getToDay(),
                                extension.getReason(),
                                extension.getExtendedAt(),
                                userNames.get(extension.getExtendedBy())))
                        .toList(),
                preview,
                sold.getCancelledAt() == null
                        ? null
                        : new ClientPackageDtos.CancellationResponse(
                                sold.getCancelledAt(),
                                userNames.get(sold.getCancelledBy()),
                                sold.getCancellationReason()));
    }
}
