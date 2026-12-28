package com.agendamentoestetica.commission.dto;

import com.agendamentoestetica.catalog.enums.CommissionType;
import com.agendamentoestetica.commission.enums.CommissionSource;
import java.math.BigDecimal;

/**
 * Regra escolhida para um serviço, copiada para a comissão.
 *
 * @param campaignName nulo fora das campanhas
 */
public record AppliedRule(CommissionSource source, String campaignName, CommissionType type, BigDecimal value) {}
