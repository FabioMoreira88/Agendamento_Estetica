import type { Payment } from "@agendamento-estetica/api-client";
import { PAYMENT_METHOD_LABELS } from "@/lib/labels";

/** Como "Cartão de crédito em 3 vezes". */
export function describePayment({ method, installments }: Pick<Payment, "method" | "installments">): string {
  const label = PAYMENT_METHOD_LABELS[method];
  return installments > 1 ? `${label} em ${installments} vezes` : label;
}

/** A regra do sinal, como deve ser dita ao cliente. */
export function describePolicy(noticeHours: number): string {
  const notice =
    noticeHours === 0
      ? "Quem cancela antes do horário marcado"
      : `Quem cancela com pelo menos ${noticeHours} ${noticeHours === 1 ? "hora" : "horas"} de antecedência`;
  return `${notice} fica com o valor como crédito ou recebe de volta. Depois disso, ou em caso de falta, o sinal fica com o estabelecimento.`;
}
