package com.agendamentoestetica.sales;

/**
 * O desconto ou o valor pago de uma conta mudou. É publicado dentro da transação da mudança: se quem escuta falhar, ela
 * também não é gravada.
 */
public record SaleChanged(ChargedSale sale) {}
