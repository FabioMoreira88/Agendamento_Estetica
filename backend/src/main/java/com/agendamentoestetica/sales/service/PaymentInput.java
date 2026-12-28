package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Conferências comuns a pagamentos, sinais e devoluções. */
public final class PaymentInput {

    private PaymentInput() {}

    /** A validação do pedido já garante no máximo duas casas. */
    public static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static int installments(PaymentMethod method, Integer requested) {
        int installments = requested == null ? 1 : requested;
        if (installments > 1 && !method.allowsInstallments()) {
            throw ApiException.invalid("Só o cartão de crédito pode ser parcelado.");
        }
        return installments;
    }

    public static void requireMoney(PaymentMethod method) {
        if (!method.movesMoney()) {
            throw ApiException.invalid("Escolha outra forma de pagamento.");
        }
    }

    /** Os cartões têm de 13 a 19 dígitos. O sistema nunca guarda o número deles. */
    public static String authorizationCode(String text) {
        String code = optional(text);
        if (code != null && code.replaceAll("[\\s.-]", "").matches("\\d{13,19}")) {
            throw ApiException.invalid("Não informe o número do cartão. Use o código que aparece no comprovante.");
        }
        return code;
    }

    public static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    public static ApiException reusedRequest() {
        return ApiException.conflict("Este pedido já foi usado com outros valores.");
    }
}
