import { expect, it } from "vitest";
import { describeDelivery } from "./notifications";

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
