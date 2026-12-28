"use client";

import { useState } from "react";
import { SelectField, text, TextField } from "@/components/form";
import { MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";
import { PAYMENT_METHOD_LABELS, type PaymentMethod } from "@/lib/labels";

const INSTALLMENTS = Array.from({ length: 12 }, (_, index) => ({
  value: String(index + 1),
  label: index === 0 ? "À vista" : `${index + 1} vezes`,
}));

/** Forma, parcelas, valor e código de um recebimento. Leia com {@link readPayment}. */
export function PaymentFields({
  methods,
  amount,
  creditBalance,
  error,
}: {
  methods: { value: PaymentMethod; label: string }[];
  amount?: number;
  /** Preenche o valor quando o cliente paga com crédito. */
  creditBalance?: number;
  error: unknown;
}) {
  const [method, setMethod] = useState<PaymentMethod>();
  const [value, setValue] = useState(toMoneyInput(amount));
  return (
    <>
      <SelectField
        label="Forma de pagamento"
        name="method"
        placeholder="Escolha"
        required
        options={methods}
        onValueChange={(next) => {
          setMethod(next as PaymentMethod);
          if (next === "CLIENT_CREDIT" && creditBalance !== undefined && amount !== undefined) {
            setValue(toMoneyInput(Math.min(creditBalance, amount)));
          }
        }}
        error={error}
      />
      {method === "CREDIT_CARD" && (
        <SelectField label="Parcelas" name="installments" defaultValue="1" options={INSTALLMENTS} error={error} />
      )}
      <TextField
        label="Valor em reais"
        name="amount"
        {...MONEY_INPUT}
        value={value}
        onChange={(event) => setValue(event.target.value)}
        required
        error={error}
      />
      {method && method !== "CASH" && method !== "CLIENT_CREDIT" && (
        <TextField
          label="Código do comprovante"
          name="authorizationCode"
          hint="Opcional, ajuda a conferir com o extrato. Nunca informe o número do cartão."
          maxLength={40}
          error={error}
        />
      )}
    </>
  );
}

export function toOptions(methods: PaymentMethod[]) {
  return methods.map((value) => ({ value, label: PAYMENT_METHOD_LABELS[value] }));
}

export function readPayment(form: FormData) {
  return {
    method: text(form, "method") as PaymentMethod,
    amount: parseMoney(text(form, "amount")) ?? 0,
    installments: Number(text(form, "installments")) || undefined,
    authorizationCode: text(form, "authorizationCode") || undefined,
  };
}
