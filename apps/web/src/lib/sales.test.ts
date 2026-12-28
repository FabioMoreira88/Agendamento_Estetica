import { describe, expect, it } from "vitest";
import { describePayment, describePolicy } from "@/lib/sales";

describe("describePayment", () => {
  it("só cita as parcelas quando há mais de uma", () => {
    expect(describePayment({ method: "PIX", installments: 1 })).toBe("Pix");
    expect(describePayment({ method: "CREDIT_CARD", installments: 3 })).toBe("Cartão de crédito em 3 vezes");
  });
});

describe("describePolicy", () => {
  it("diz o prazo por extenso", () => {
    expect(describePolicy(24)).toContain("pelo menos 24 horas de antecedência");
    expect(describePolicy(1)).toContain("pelo menos 1 hora de antecedência");
    expect(describePolicy(0)).toContain("antes do horário marcado");
  });
});
