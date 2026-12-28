import { describe, expect, it } from "vitest";
import { describePayment } from "@/lib/sales";

describe("describePayment", () => {
  it("só cita as parcelas quando há mais de uma", () => {
    expect(describePayment({ method: "PIX", installments: 1 })).toBe("Pix");
    expect(describePayment({ method: "CREDIT_CARD", installments: 3 })).toBe("Cartão de crédito em 3 vezes");
  });
});
