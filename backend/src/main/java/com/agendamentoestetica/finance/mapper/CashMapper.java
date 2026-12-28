package com.agendamentoestetica.finance.mapper;

import com.agendamentoestetica.finance.dto.CashDtos;
import com.agendamentoestetica.finance.entity.CashSession;
import com.agendamentoestetica.finance.entity.MoneyMovement;
import com.agendamentoestetica.finance.enums.MovementType;
import com.agendamentoestetica.finance.repository.MoneyMovementRepository;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class CashMapper {

    private final MoneyMovementRepository movements;
    private final UnitDirectory units;
    private final UserDirectory users;

    public CashMapper(MoneyMovementRepository movements, UnitDirectory units, UserDirectory users) {
        this.movements = movements;
        this.units = units;
        this.users = users;
    }

    public Map<UUID, CashDtos.Response> toResponses(Collection<CashSession> sessions) {
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(sessions.stream().map(CashSession::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> names = names(sessions.stream()
                .flatMap(session ->
                        Stream.of(session.getOpenedBy(), session.getClosedBy(), session.getJustifiedBy())));
        return sessions.stream()
                .collect(Collectors.toMap(
                        CashSession::getId,
                        session -> new CashDtos.Response(
                                session.getId(),
                                unitsById.get(session.getUnitId()),
                                session.isOpen(),
                                session.getOpeningAmount(),
                                session.getOpenedAt(),
                                names.get(session.getOpenedBy()),
                                session.getClosedAt(),
                                names.get(session.getClosedBy()),
                                session.getCountedAmount(),
                                session.getExpectedAmount(),
                                session.getDifference(),
                                session.getDifferenceReason(),
                                names.get(session.getJustifiedBy()),
                                session.needsJustification())));
    }

    /** Com o caixa aberto, a resposta omite as vendas. Quem conta o dinheiro não deve saber antes quanto espera achar. */
    public CashDtos.DetailsResponse toDetails(CashSession session) {
        List<MoneyMovement> found = movements.findBySessionIdOrderByOccurredAtDescIdDesc(session.getId());
        List<MoneyMovement> visible = found.stream()
                .filter(movement -> !session.isOpen() || movement.getType().isManual())
                .toList();
        Map<UUID, String> names = names(visible.stream().map(MoneyMovement::getActorId));
        return new CashDtos.DetailsResponse(
                toResponses(List.of(session)).get(session.getId()),
                session.isOpen() ? null : summarize(found),
                visible.stream()
                        .map(movement -> new CashDtos.MovementResponse(
                                movement.getId(),
                                movement.getType(),
                                movement.getMethod(),
                                movement.getAmount(),
                                movement.getSubjectId(),
                                movement.getReason(),
                                movement.getOccurredAt(),
                                names.get(movement.getActorId())))
                        .toList());
    }

    private static CashDtos.Summary summarize(List<MoneyMovement> movements) {
        Map<PaymentMethod, List<MoneyMovement>> byMethod = movements.stream()
                .filter(movement -> !movement.getType().isManual())
                .collect(Collectors.groupingBy(
                        MoneyMovement::getMethod, () -> new EnumMap<>(PaymentMethod.class), Collectors.toList()));
        return new CashDtos.Summary(
                byMethod.entrySet().stream()
                        .map(entry -> {
                            BigDecimal received =
                                    sum(entry.getValue(), movement -> movement.getAmount().signum() > 0);
                            BigDecimal returned =
                                    sum(entry.getValue(), movement -> movement.getAmount().signum() < 0);
                            return new CashDtos.MethodTotal(
                                    entry.getKey(), received, returned, received.subtract(returned));
                        })
                        .toList(),
                sum(movements, movement -> movement.getType() == MovementType.SUPPLY),
                sum(movements, movement -> movement.getType() == MovementType.WITHDRAWAL));
    }

    /** Sempre positiva, para entradas ou para saídas. */
    private static BigDecimal sum(List<MoneyMovement> movements, Predicate<MoneyMovement> filter) {
        return movements.stream()
                .filter(filter)
                .map(MoneyMovement::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .abs();
    }

    /** Aceita {@code null} na busca, porque nem todo caixa foi fechado ou justificado. */
    private Map<UUID, String> names(Stream<UUID> ids) {
        Map<UUID, String> names = new HashMap<>();
        for (UserSummary user : users.findByIds(ids.filter(Objects::nonNull).collect(Collectors.toSet()))) {
            names.put(user.id(), user.name());
        }
        return names;
    }
}
