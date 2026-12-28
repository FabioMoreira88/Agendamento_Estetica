package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.sales.enums.PaymentMethod;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Taxas e prazos da operadora em uma unidade. Mudar não altera as parcelas já geradas. */
@Entity
public class CardTerms {

    @Id
    private UUID unitId;

    @Column(nullable = false)
    private boolean anticipated;

    @ElementCollection
    @CollectionTable(name = "card_rate", joinColumns = @JoinColumn(name = "unit_id"))
    private Set<CardRate> rates = new HashSet<>();

    protected CardTerms() {}

    public CardTerms(UUID unitId) {
        this.unitId = unitId;
    }

    public void change(boolean anticipated, List<CardRate> rates) {
        this.anticipated = anticipated;
        this.rates.retainAll(rates);
        this.rates.addAll(rates);
    }

    public Optional<CardRate> findRate(PaymentMethod method, int installments) {
        return rates.stream()
                .filter(rate -> rate.method() == method && rate.installments() == installments)
                .findFirst();
    }

    public boolean isAnticipated() {
        return anticipated;
    }

    public List<CardRate> getRates() {
        return rates.stream()
                .sorted(Comparator.comparing(CardRate::method).thenComparing(CardRate::installments))
                .toList();
    }
}
