package com.agendamentoestetica.finance.mapper;

import com.agendamentoestetica.finance.dto.ExpenseCategoryDtos;
import com.agendamentoestetica.finance.dto.PayableDtos;
import com.agendamentoestetica.finance.entity.ExpenseCategory;
import com.agendamentoestetica.finance.entity.Payable;
import com.agendamentoestetica.finance.entity.PayablePayment;
import com.agendamentoestetica.finance.entity.Supplier;
import com.agendamentoestetica.finance.enums.PayableStatus;
import com.agendamentoestetica.finance.repository.ExpenseCategoryRepository;
import com.agendamentoestetica.finance.repository.SupplierRepository;
import com.agendamentoestetica.finance.service.CardReceivableService;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class PayableMapper {

    private final UnitDirectory units;
    private final UserDirectory users;
    private final SupplierRepository suppliers;
    private final ExpenseCategoryRepository categories;

    public PayableMapper(
            UnitDirectory units,
            UserDirectory users,
            SupplierRepository suppliers,
            ExpenseCategoryRepository categories) {
        this.units = units;
        this.users = users;
        this.suppliers = suppliers;
        this.categories = categories;
    }

    /** Busca os nomes de todas de uma vez, para não consultar o banco a cada conta. */
    public Map<UUID, PayableDtos.Response> toResponses(List<Payable> payables) {
        Map<UUID, UnitSummary> unitsById = units.findByIds(ids(payables, Payable::getUnitId)).stream()
                .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, ExpenseCategoryDtos.Response> categoriesById =
                categories.findAllById(ids(payables, Payable::getCategoryId)).stream()
                        .collect(Collectors.toMap(ExpenseCategory::getId, PayableMapper::toCategory));
        Map<UUID, String> supplierNames = suppliers.findAllById(ids(payables, Payable::getSupplierId)).stream()
                .collect(Collectors.toMap(Supplier::getId, Supplier::getName));
        Map<UUID, String> userNames = userNames(payables);
        return payables.stream()
                .collect(Collectors.toMap(Payable::getId, payable -> {
                    UnitSummary unit = unitsById.get(payable.getUnitId());
                    UUID supplierId = payable.getSupplierId();
                    return new PayableDtos.Response(
                            payable.getId(),
                            unit,
                            categoriesById.get(payable.getCategoryId()),
                            supplierId == null
                                    ? null
                                    : new PayableDtos.SupplierReference(supplierId, supplierNames.get(supplierId)),
                            payable.getDescription(),
                            payable.getNotes(),
                            payable.getAmount(),
                            payable.getDueOn(),
                            payable.getReferenceMonth().toString(),
                            payable.getSeriesPosition(),
                            payable.getSeriesSize(),
                            payable.getStatus(),
                            payable.getStatus() == PayableStatus.OPEN
                                    && payable.getDueOn().isBefore(CardReceivableService.today(unit)),
                            payable.getPayments().stream()
                                    .map(payment -> toPayment(payment, userNames))
                                    .toList(),
                            payable.getCancellationReason(),
                            payable.getVersion());
                }));
    }

    public static ExpenseCategoryDtos.Response toCategory(ExpenseCategory category) {
        return new ExpenseCategoryDtos.Response(
                category.getId(), category.getName(), category.getKind(), category.isActive(), category.getVersion());
    }

    private static PayableDtos.PaymentResponse toPayment(PayablePayment payment, Map<UUID, String> userNames) {
        return new PayableDtos.PaymentResponse(
                payment.getMethod(),
                payment.getAmount(),
                payment.getPaidOn(),
                payment.getCreatedAt(),
                userNames.get(payment.getCreatedBy()),
                payment.getReversedAt(),
                userNames.get(payment.getReversedBy()),
                payment.getReversalReason());
    }

    /** Aceita null na busca, porque nem todo pagamento foi desfeito. */
    private Map<UUID, String> userNames(List<Payable> payables) {
        Set<UUID> actors = payables.stream()
                .flatMap(payable -> payable.getPayments().stream())
                .flatMap(payment -> Stream.of(payment.getCreatedBy(), payment.getReversedBy()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, String> names = new HashMap<>();
        for (UserSummary user : users.findByIds(actors)) {
            names.put(user.id(), user.name());
        }
        return names;
    }

    private static Set<UUID> ids(List<Payable> payables, Function<Payable, UUID> id) {
        return payables.stream().map(id).filter(Objects::nonNull).collect(Collectors.toSet());
    }
}
