import { expect, it } from "vitest";
import { screenOf } from "./push-state";

it("o toque no aviso abre o assunto dele", () => {
  expect(screenOf({ type: "APPOINTMENT_REMINDER", subjectId: "a" })).toEqual({
    pathname: "/horario/[id]",
    params: { id: "a" },
  });
  expect(screenOf({ type: "PAYMENT_PENDING", subjectId: "a" })).toBe("/pagamentos");
  expect(screenOf({ type: "PACKAGE_EXPIRING", subjectId: "a" })).toBe("/pacotes");
});

it("um aviso que esta versão não conhece abre o início", () => {
  expect([screenOf({ type: "OUTRO" }), screenOf({}), screenOf(null)]).toEqual(["/", "/", "/"]);
});
