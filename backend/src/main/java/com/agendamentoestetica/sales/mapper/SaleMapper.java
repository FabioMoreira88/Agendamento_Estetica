package com.agendamentoestetica.sales.mapper;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.sales.ChargedSale;
import com.agendamentoestetica.sales.dto.SaleDtos;
import com.agendamentoestetica.sales.entity.Payment;
import com.agendamentoestetica.sales.entity.Refund;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.entity.SaleItem;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class SaleMapper {

    private final UnitDirectory units;
    private final ClientDirectory clients;
    private final ProfessionalDirectory professionals;
    private final UserDirectory users;

    public SaleMapper(
            UnitDirectory units, ClientDirectory clients, ProfessionalDirectory professionals, UserDirectory users) {
        this.units = units;
        this.clients = clients;
        this.professionals = professionals;
        this.users = users;
    }

    /** Busca os nomes de todas de uma vez, para não consultar o banco a cada conta. */
    public Map<UUID, SaleDtos.Response> toResponses(List<Sale> sales) {
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(sales.stream().map(Sale::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> clientNames =
                clients.findByIds(sales.stream().map(Sale::getClientId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        return sales.stream()
                .collect(Collectors.toMap(
                        Sale::getId,
                        sale -> new SaleDtos.Response(
                                sale.getId(),
                                unitsById.get(sale.getUnitId()),
                                new SaleDtos.ClientResponse(sale.getClientId(), clientNames.get(sale.getClientId())),
                                sale.getAppointmentId(),
                                sale.getPackageId(),
                                sale.getCreatedAt(),
                                sale.getStatus(),
                                sale.getTotal().add(sale.getCancelled()).add(sale.getDiscount()),
                                sale.getDiscount(),
                                sale.getCancelled(),
                                sale.getTotal(),
                                sale.getPaid(),
                                sale.getBalance(),
                                sale.getVersion())));
    }

    public static ChargedSale toCharged(Sale sale) {
        return new ChargedSale(
                sale.getId(),
                sale.getUnitId(),
                sale.getAppointmentId(),
                sale.getPackageId(),
                sale.getTotal(),
                sale.getPaid(),
                sale.getItems().stream()
                        .map(item -> new ChargedSale.ChargedService(
                                item.getId(),
                                item.getServiceId(),
                                item.getProfessionalId(),
                                item.getDescription(),
                                item.getTotal()))
                        .toList());
    }

    public SaleDtos.DetailsResponse toDetails(Sale sale) {
        Map<UUID, String> professionalNames = professionals.findNames(
                sale.getItems().stream()
                        .map(SaleItem::getProfessionalId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()));
        Map<UUID, String> userNames = users
                .findByIds(sale.getPayments().stream()
                        .flatMap(payment -> Stream.concat(
                                Stream.of(payment.getReceivedBy()),
                                payment.getRefunds().stream().map(Refund::getRefundedBy)))
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        return new SaleDtos.DetailsResponse(
                toResponses(List.of(sale)).get(sale.getId()),
                sale.getItems().stream()
                        .map(item -> new SaleDtos.ItemResponse(
                                item.getId(),
                                item.getDescription(),
                                item.getProfessionalId() == null
                                        ? null
                                        : professionalNames.get(item.getProfessionalId()),
                                item.getPrice(),
                                item.getDiscount(),
                                item.getTotal()))
                        .toList(),
                sale.getDiscountReason(),
                sale.getPayments().stream()
                        .map(payment -> toResponse(payment, userNames))
                        .toList());
    }

    private static SaleDtos.PaymentResponse toResponse(Payment payment, Map<UUID, String> userNames) {
        return new SaleDtos.PaymentResponse(
                payment.getId(),
                payment.getMethod(),
                payment.getAmount(),
                payment.getInstallments(),
                payment.getAuthorizationCode(),
                payment.getReceivedAt(),
                userNames.get(payment.getReceivedBy()),
                payment.getRefundable(),
                payment.getRefunds().stream()
                        .map(refund -> new SaleDtos.RefundResponse(
                                refund.getId(),
                                refund.getAmount(),
                                refund.getReason(),
                                refund.isCredited() || !payment.getMethod().movesMoney(),
                                refund.getRefundedAt(),
                                userNames.get(refund.getRefundedBy())))
                        .toList());
    }
}
