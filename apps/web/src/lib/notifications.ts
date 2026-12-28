import type { Notification, NotificationDelivery } from "@agendamento-estetica/api-client";
import { formatInstant } from "@/lib/format";

export type NotificationType = Notification["type"];
export type DeliveryStatus = NotificationDelivery["status"];

export const NOTIFICATION_LABELS: Record<NotificationType, string> = {
  APPOINTMENT_BOOKED: "Horário marcado",
  APPOINTMENT_CONFIRMED: "Horário confirmado",
  APPOINTMENT_RESCHEDULED: "Horário alterado",
  APPOINTMENT_CANCELLED: "Horário cancelado",
  APPOINTMENT_REMINDER: "Lembrete do horário",
  PAYMENT_RECEIVED: "Pagamento recebido",
  PAYMENT_PENDING: "Pagamento pendente",
  PACKAGE_EXPIRING: "Pacote perto de vencer",
};

export const DELIVERY_STATUS_LABELS: Record<DeliveryStatus, string> = {
  PENDING: "Na fila",
  SENDING: "Enviando",
  SENT: "Enviado",
  FAILED: "Falhou",
  SKIPPED: "Não enviado",
};

const CHANNEL_LABELS: Record<NotificationDelivery["channel"], string> = { EMAIL: "e-mail" };

const SKIP_REASONS: Record<NonNullable<NotificationDelivery["skipReason"]>, string> = {
  CHANNEL_OFF: "o envio estava desligado",
  NO_ADDRESS: "falta o endereço no cadastro do cliente",
  SUPERSEDED: "algo mudou antes do envio",
  EXPIRED: "o prazo do aviso passou",
};

const FAILURES: Record<Exclude<NotificationDelivery["attempts"][number]["result"], "SENT">, string> = {
  ADDRESS_REJECTED: "o endereço não existe ou não recebe mensagens",
  NOT_AUTHENTICATED: "o serviço de envio recusou a senha do sistema",
  UNAVAILABLE: "o serviço de envio não respondeu",
  INTERRUPTED: "o sistema parou durante o envio, e o cliente pode ter recebido",
};

/** O que aconteceu com o envio, em uma frase. */
export function describeDelivery(delivery: NotificationDelivery, timeZone: string): string {
  const channel = CHANNEL_LABELS[delivery.channel];
  const last = delivery.attempts.at(-1);
  const failure = last && last.result !== "SENT" ? FAILURES[last.result] : undefined;
  switch (delivery.status) {
    case "SENT":
      return `Por ${channel}${delivery.finishedAt ? `, em ${formatInstant(delivery.finishedAt, timeZone)}` : ""}`;
    case "SKIPPED":
      return `Por ${channel}: ${delivery.skipReason ? SKIP_REASONS[delivery.skipReason] : "não foi preciso"}`;
    case "FAILED":
      return `Por ${channel}: ${failure ?? "motivo desconhecido"}`;
    default:
      return failure && delivery.nextTryAt
        ? `Por ${channel}: ${failure}. Nova tentativa em ${formatInstant(delivery.nextTryAt, timeZone)}`
        : `Por ${channel}`;
  }
}
