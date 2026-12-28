package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.stock.dto.StockMovementDtos;
import com.agendamentoestetica.stock.entity.StockMovement;
import com.agendamentoestetica.stock.mapper.StockMovementMapper;
import com.agendamentoestetica.stock.repository.StockMovementRepository;
import com.agendamentoestetica.stock.specification.StockMovementFilter;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockMovementService {

    private final StockMovementRepository movements;
    private final StockMovementMapper mapper;

    public StockMovementService(StockMovementRepository movements, StockMovementMapper mapper) {
        this.movements = movements;
        this.mapper = mapper;
    }

    /** Das mais novas para as mais antigas. */
    @Transactional(readOnly = true)
    public PageResponse<StockMovementDtos.Response> list(StockMovementFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(StockPermissions.MANAGE);
        Page<StockMovement> found = movements.findAll(
                filter.toSpecification(scope),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "operation.createdAt", "id")));
        Map<UUID, StockMovementDtos.Response> responses = mapper.toResponses(found.getContent()).stream()
                .collect(Collectors.toMap(StockMovementDtos.Response::id, Function.identity()));
        return PageResponse.of(found, movement -> responses.get(movement.getId()));
    }
}
