package com.agendamentoestetica.catalog;

import com.agendamentoestetica.catalog.enums.CommissionType;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Comissão cadastrada no próprio serviço.
 *
 * @param type nulo, junto com o valor, quando o serviço não tem comissão própria
 */
public record ServiceCommission(UUID serviceId, UUID categoryId, CommissionType type, BigDecimal value) {}
