package com.agendamentoestetica.sales;

import com.agendamentoestetica.sales.enums.PaymentMethod;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Dinheiro que entrou ou saiu de uma unidade. Publicado na mesma transação do registro, então quem escuta pode
 * recusá-lo. O uso de sinal e de crédito não gera este evento, porque o dinheiro já tinha entrado antes.
 *
 * @param sourceId o pagamento, estorno, sinal ou lançamento de crédito
 * @param subjectId a conta, no pagamento e no estorno; o agendamento, no sinal; ou o cliente, na devolução de crédito
 * @param amount negativo quando sai
 * @param authorizationCode código do comprovante, ou nulo
 * @param refundedPaymentId o pagamento devolvido, só no estorno
 */
public record MoneyMoved(
        Cause cause,
        UUID unitId,
        UUID clientId,
        UUID sourceId,
        UUID subjectId,
        PaymentMethod method,
        BigDecimal amount,
        int installments,
        String authorizationCode,
        UUID refundedPaymentId) {

    public enum Cause {
        SALE_PAYMENT,
        SALE_REFUND,
        DEPOSIT,
        CREDIT_PAYOUT
    }
}
