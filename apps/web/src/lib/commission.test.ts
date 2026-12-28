import type { Commission } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";
import { describeCalculation, describePeriod, describeTarget, formatRate } from "./commission";

const plain = (text: string) => text.replaceAll("\u00a0", " ");

describe("describeCalculation", () => {
  const commission = { base: 150, type: "PERCENT", value: 40, source: "SERVICE" } as Commission;

  it("explica a conta e de onde veio a regra", () => {
    expect(plain(describeCalculation(commission))).toBe("40% de R$ 150,00, regra por serviço");
    expect(plain(describeCalculation({ ...commission, source: "CAMPAIGN", campaign: "Verão" }))).toBe(
      "40% de R$ 150,00, campanha Verão",
    );
    expect(plain(describeCalculation({ ...commission, type: "FIXED", value: 7 }))).toBe(
      "R$ 7,00 por atendimento, regra por serviço",
    );
  });

  it("avisa quando não havia regra", () => {
    expect(plain(describeCalculation({ base: 80.5 } as Commission))).toBe("Preço de R$ 80,50, sem regra de comissão");
  });
});

it("descreve a quem a regra se aplica e quando", () => {
  const rule = { id: "1", source: "CAMPAIGN", type: "PERCENT", value: 12.5, editable: true, version: 0 } as const;
  expect(describeTarget(rule)).toBe("Todos os serviços");
  expect(describeTarget({ ...rule, professional: { id: "2", name: "Ana" }, service: { id: "3", name: "Facial" } })).toBe(
    "Ana, Facial",
  );
  expect(describeTarget({ ...rule, category: { id: "4", name: "Rosto" } })).toBe("Categoria Rosto");
  expect(describePeriod({ name: "Verão", startsOn: "2027-01-01", endsOn: "2027-01-31" })).toBe(
    "De 01/01/2027 a 31/01/2027",
  );
  expect(formatRate(rule.type, rule.value)).toBe("12,5%");
});
