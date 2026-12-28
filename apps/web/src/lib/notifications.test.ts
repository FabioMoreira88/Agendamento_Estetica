import type { NotificationDelivery } from "@agendamento-estetica/api-client";
import { expect, it } from "vitest";
import { describeDelivery, visibleDeliveries } from "./notifications";

const ZONE = "America/Sao_Paulo";
const delivery = { channel: "EMAIL", retryable: false, attempts: [] } as const;

it("explica por que o aviso não saiu", () => {
  expect(describeDelivery({ ...delivery, attempts: [], status: "SKIPPED", skipReason: "NO_ADDRESS" }, ZONE)).toBe(
    "Por e-mail: falta o endereço no cadastro do cliente",
  );
});

it("mostra a falha e quando será a próxima tentativa", () => {
  const text = describeDelivery(
    {
      ...delivery,
      status: "PENDING",
      nextTryAt: "2027-03-10T17:10:00Z",
      attempts: [{ attemptedAt: "2027-03-10T17:00:00Z", result: "UNAVAILABLE" }],
    },
    ZONE,
  );
  expect(text).toContain("o serviço de envio não respondeu. Nova tentativa em");
  expect(text).toContain("14:10");
});

it("na fila, sem falhas, só diz por onde vai", () => {
  expect(describeDelivery({ ...delivery, attempts: [], status: "PENDING", nextTryAt: "2027-03-10T17:10:00Z" }, ZONE)).toBe(
    "Por e-mail",
  );
});

it("diz quando o WhatsApp chegou ao cliente", () => {
  const text = describeDelivery(
    {
      ...delivery,
      channel: "WHATSAPP",
      status: "SENT",
      finishedAt: "2027-03-10T17:00:00Z",
      deliveredAt: "2027-03-10T17:10:00Z",
      attempts: [{ attemptedAt: "2027-03-10T17:00:00Z", result: "SENT" }],
    },
    ZONE,
  );
  expect(text).toContain("Por WhatsApp, recebido em");
  expect(text).toContain("14:10");
});

it("não mostra o canal de reserva enquanto ele não é usado", () => {
  const whatsapp: NotificationDelivery = { ...delivery, channel: "WHATSAPP", attempts: [], status: "SENT" };
  const email: NotificationDelivery = { ...delivery, attempts: [], status: "SKIPPED", skipReason: "OTHER_CHANNEL" };
  expect(visibleDeliveries([email, whatsapp])).toEqual([whatsapp]);
});

it("explica por que o aviso não foi pelo aplicativo", () => {
  const app: NotificationDelivery = {
    ...delivery,
    channel: "APP",
    attempts: [],
    status: "SKIPPED",
    skipReason: "NO_ADDRESS",
  };
  expect(describeDelivery(app, ZONE)).toBe("Por aplicativo: o cliente não ativou os avisos no celular");
});
