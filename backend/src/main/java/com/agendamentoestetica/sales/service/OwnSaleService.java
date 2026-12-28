package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.dto.OwnSaleDtos;
import com.agendamentoestetica.sales.entity.Payment;
import com.agendamentoestetica.sales.entity.Refund;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.entity.SaleItem;
import com.agendamentoestetica.sales.enums.DepositStatus;
import com.agendamentoestetica.sales.repository.CreditEntryRepository;
import com.agendamentoestetica.sales.repository.DepositRepository;
import com.agendamentoestetica.sales.repository.SaleRepository;
import com.agendamentoestetica.shared.dto.PageResponse;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contas do próprio cliente. Só consulta. */
@Service
@Transactional(readOnly = true)
public class OwnSaleService {

    private final SaleRepository sales;
    private final DepositRepository deposits;
    private final CreditEntryRepository credits;
    private final ClientDirectory clients;
    private final UnitDirectory units;

    public OwnSaleService(
            SaleRepository sales,
            DepositRepository deposits,
            CreditEntryRepository credits,
            ClientDirectory clients,
            UnitDirectory units) {
        this.sales = sales;
        this.deposits = deposits;
        this.credits = credits;
        this.clients = clients;
        this.units = units;
    }

    public PageResponse<OwnSaleDtos.Response> list(int page, int size) {
        Page<Sale> found = sales.findByClientIdInOrderByCreatedAtDescIdDesc(
                clients.requireOwn().ids(), PageRequest.of(page, size));
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(found.stream().map(Sale::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        return PageResponse.of(
                found,
                sale -> new OwnSaleDtos.Response(
                        sale.getId(),
                        unitsById.get(sale.getUnitId()),
                        sale.getAppointmentId(),
                        sale.getPackageId(),
                        sale.getCreatedAt(),
                        sale.getStatus(),
                        sale.getItems().stream().map(SaleItem::getDescription).toList(),
                        sale.getDiscount(),
                        sale.getTotal(),
                        sale.getPaid(),
                        sale.getBalance(),
                        sale.getPayments().stream().map(OwnSaleService::toResponse).toList()));
    }

    public OwnSaleDtos.BalanceResponse balance() {
        Set<UUID> own = clients.requireOwn().ids();
        return new OwnSaleDtos.BalanceResponse(
                sales.sumUnpaidOf(own),
                credits.sumBalance(own),
                deposits.findByClientIdInAndStatusOrderByReceivedAtDescIdDesc(own, DepositStatus.HELD).stream()
                        .map(deposit -> new OwnSaleDtos.DepositResponse(
                                deposit.getAppointmentId(), deposit.getAmount(), deposit.getReceivedAt()))
                        .toList());
    }

    private static OwnSaleDtos.PaymentResponse toResponse(Payment payment) {
        return new OwnSaleDtos.PaymentResponse(
                payment.getMethod(),
                payment.getAmount(),
                payment.getInstallments(),
                payment.getRefunds().stream().map(Refund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                payment.getReceivedAt());
    }
}
