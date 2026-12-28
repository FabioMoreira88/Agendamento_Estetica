import type { Payment } from "@agendamento-estetica/api-client";
import { PAYMENT_METHOD_LABELS } from "@/lib/labels";

/** Como "Cartão de crédito em 3 vezes". */
export function describePayment({ method, installments }: Pick<Payment, "method" | "installments">): string {
  const label = PAYMENT_METHOD_LABELS[method];
  return installments > 1 ? `${label} em ${installments} vezes` : label;
}
