import { describe, expect, it } from "vitest";
import { describeRemaining, describeTemplate } from "./packages";

describe("pacotes", () => {
  it("descreve o conteúdo de um modelo", () => {
    const service = (name: string) => ({ id: name, name, active: true });
    expect(
      describeTemplate([
        { service: service("Facial"), sessions: 10, price: 900 },
        { service: service("Massagem"), sessions: 1, price: 80 },
      ]),
    ).toBe("10 sessões de Facial, 1 sessão de Massagem");
  });

  it("descreve o que resta", () => {
    const item = { serviceId: "a", description: "Facial", sessions: 10 };
    expect(describeRemaining({ ...item, used: 7, remaining: 3 })).toBe("Facial: restam 3 de 10");
    expect(describeRemaining({ ...item, used: 9, remaining: 1 })).toBe("Facial: resta 1 de 10");
    expect(describeRemaining({ ...item, used: 10, remaining: 0 })).toBe("Facial: todas as sessões usadas");
  });
});
