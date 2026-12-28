package com.agendamentoestetica.finance.internal;


import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.sales.PaymentMethod;
import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.CurrentUser;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Taxas da operadora em cada unidade. Mudar vale para as próximas vendas. */
@Service
class CardTermsService {

    private final CardTermsRepository terms;
    private final UnitDirectory units;
    private final AuditTrail audit;

    CardTermsService(CardTermsRepository terms, UnitDirectory units, AuditTrail audit) {
        this.terms = terms;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    CardDtos.TermsResponse get(UUID unitId) {
        requireUnit(unitId);
        return toResponse(terms.findById(unitId).orElseGet(() -> new CardTerms(unitId)));
    }

    @Transactional
    CardDtos.TermsResponse change(UUID unitId, CardDtos.TermsRequest request) {
        requireUnit(unitId);
        Set<String> seen = new HashSet<>();
        for (CardDtos.Rate rate : request.rates()) {
            if (!CardReceivableService.PAID_BY_OPERATOR.contains(rate.method())
                    || (rate.installments() > 1 && rate.method() != PaymentMethod.CREDIT_CARD)
                    || !seen.add(rate.method() + " " + rate.installments())) {
                throw ApiException.invalid("Informe uma taxa para cada forma de pagamento e número de parcelas.");
            }
        }
        CardTerms current = terms.findById(unitId).orElseGet(() -> new CardTerms(unitId));
        Map<String, Object> before = state(current);
        current.change(
                request.anticipated(),
                request.rates().stream()
                        .map(rate -> new CardRate(
                                rate.method(),
                                rate.installments(),
                                rate.percent().setScale(2, RoundingMode.UNNECESSARY),
                                rate.days()))
                        .toList());
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(current));
        if (!changes.isEmpty()) {
            terms.saveAndFlush(current);
            audit.record(new AuditEntry("unit.card_terms_changed", "unit", unitId, unitId, changes));
        }
        return toResponse(current);
    }

    private void requireUnit(UUID unitId) {
        if (!CurrentUser.requireScope(CardReceivableService.MANAGE).includes(unitId)
                || units.findByIds(List.of(unitId)).isEmpty()) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
    }

    /** Cada taxa vira um texto como "CREDIT_CARD 3 4.99 30", que a tela de auditoria traduz. */
    private static Map<String, Object> state(CardTerms terms) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("anticipated", terms.isAnticipated());
        state.put(
                "cardRates",
                terms.getRates().stream()
                        .map(rate -> "%s %d %s %d"
                                .formatted(
                                        rate.method(),
                                        rate.installments(),
                                        rate.percent().toPlainString(),
                                        rate.days()))
                        .toList());
        return state;
    }

    private static CardDtos.TermsResponse toResponse(CardTerms terms) {
        return new CardDtos.TermsResponse(
                terms.isAnticipated(),
                terms.getRates().stream()
                        .map(rate -> new CardDtos.Rate(rate.method(), rate.installments(), rate.percent(), rate.days()))
                        .toList());
    }
}
