import { expect, it } from "vitest";
import { formatAddress, formatCpf, formatPlainDate } from "./format";

it("formata CPF e data de nascimento", () => {
  expect(formatCpf("52998224725")).toBe("529.982.247-25");
  expect(formatPlainDate("1990-05-01")).toBe("01/05/1990");
});

it("junta só as partes preenchidas do endereço", () => {
  expect(formatAddress({ street: "Rua A", number: "10", city: "Campinas", state: "SP" })).toBe(
    "Rua A, 10 · Campinas/SP",
  );
  expect(formatAddress({})).toBe("");
});
