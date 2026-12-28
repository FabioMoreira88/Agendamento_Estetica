import type { Notification } from "@agendamento-estetica/api-client";

/**
 * - new: a pessoa ainda não respondeu se quer avisos
 * - refused: não quis, mas ainda dá para perguntar
 * - blocked: só os ajustes do celular mudam
 * - unavailable: este aplicativo não recebe avisos
 */
export type PushState = "on" | "new" | "refused" | "blocked" | "unavailable";

/** A tela de que o aviso trata. */
export function screenOf(data: Record<string, unknown> | null | undefined) {
  const type = data?.type as Notification["type"] | undefined;
  switch (type) {
    case "APPOINTMENT_BOOKED":
    case "APPOINTMENT_CONFIRMED":
    case "APPOINTMENT_RESCHEDULED":
    case "APPOINTMENT_CANCELLED":
    case "APPOINTMENT_REMINDER":
      return typeof data?.subjectId === "string"
        ? ({ pathname: "/horario/[id]", params: { id: data.subjectId } } as const)
        : ("/" as const);
    case "PAYMENT_RECEIVED":
    case "PAYMENT_PENDING":
      return "/pagamentos" as const;
    case "PACKAGE_EXPIRING":
      return "/pacotes" as const;
    default:
      return "/" as const;
  }
}
