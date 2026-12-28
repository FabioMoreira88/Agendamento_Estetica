package com.agendamentoestetica.stock.mapper;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.finance.SupplierDirectory;
import com.agendamentoestetica.finance.SupplierSummary;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.stock.dto.StockMovementDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.StockLot;
import com.agendamentoestetica.stock.entity.StockMovement;
import com.agendamentoestetica.stock.entity.StockOperation;
import com.agendamentoestetica.stock.repository.StockOperationRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Busca os nomes de todas de uma vez, para não consultar o banco a cada movimentação. */
@Component
public class StockMovementMapper {

    private final StockOperationRepository operations;
    private final UnitDirectory units;
    private final UserDirectory users;
    private final SupplierDirectory suppliers;
    private final ServiceCatalog catalog;

    public StockMovementMapper(
            StockOperationRepository operations,
            UnitDirectory units,
            UserDirectory users,
            SupplierDirectory suppliers,
            ServiceCatalog catalog) {
        this.operations = operations;
        this.units = units;
        this.users = users;
        this.suppliers = suppliers;
        this.catalog = catalog;
    }

    public List<StockMovementDtos.Response> toResponses(List<StockMovement> movements) {
        List<StockOperation> parents =
                movements.stream().map(StockMovement::getOperation).distinct().toList();
        Set<UUID> reversible = operations.findReversible(collect(parents, StockOperation::getId));
        Map<UUID, UnitSummary> unitsById = units.findByIds(collect(parents, StockOperation::getUnitId)).stream()
                .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> userNames = users.findByIds(collect(parents, StockOperation::getCreatedBy)).stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        Map<UUID, String> supplierNames =
                suppliers.findByIds(collect(parents, StockOperation::getSupplierId)).stream()
                        .collect(Collectors.toMap(SupplierSummary::id, SupplierSummary::name));
        Map<UUID, String> serviceNames = catalog.findByIds(collect(movements, StockMovement::getServiceId)).stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        return movements.stream()
                .map(movement -> {
                    StockOperation operation = movement.getOperation();
                    Product product = movement.getBalance().getProduct();
                    StockLot lot = movement.getLot();
                    return new StockMovementDtos.Response(
                            movement.getId(),
                            operation.getId(),
                            operation.getKind(),
                            unitsById.get(operation.getUnitId()),
                            new StockMovementDtos.ProductResponse(
                                    product.getId(), product.getName(), product.getMeasure()),
                            movement.getQuantity(),
                            movement.getCost(),
                            movement.getBalanceAfter(),
                            lot == null ? null : lot.getCode(),
                            lot == null ? null : lot.getExpiresOn(),
                            supplierNames.get(operation.getSupplierId()),
                            operation.getDocument(),
                            operation.getReason(),
                            operation.getAppointmentId(),
                            serviceNames.get(movement.getServiceId()),
                            operation.getCreatedAt(),
                            userNames.get(operation.getCreatedBy()),
                            reversible.contains(operation.getId()));
                })
                .toList();
    }

    private static <T> Set<UUID> collect(List<T> items, Function<T, UUID> id) {
        return items.stream().map(id).filter(Objects::nonNull).collect(Collectors.toSet());
    }
}
