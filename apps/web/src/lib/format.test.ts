import { expect, it } from "vitest";
import {
  formatAddress,
  formatCpf,
  formatDuration,
  formatPlainDate,
  MONEY_PATTERN,
  parseMoney,
  toMoneyInput,
} from "./format";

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

it.each([
  ["149,90", 149.9],
  ["149.90", 149.9],
  ["1.234,5", 1234.5],
  ["1.234", 1234],
  ["1.234.567,89", 1234567.89],
  ["80", 80],
])("lê o valor %s", (typed, value) => {
  expect(typed).toMatch(new RegExp(`^(?:${MONEY_PATTERN})$`, "v"));
  expect(parseMoney(typed)).toBe(value);
  expect(parseMoney(toMoneyInput(value))).toBe(value);
});

it.each(["-1", "1,234", "10,999", "1.23,4", "abc"])("recusa o valor %s", (typed) => {
  expect(typed).not.toMatch(new RegExp(`^(?:${MONEY_PATTERN})$`, "v"));
});

it("formata a duração", () => {
  expect([0, 45, 60, 90].map(formatDuration)).toEqual(["0 min", "45 min", "1 h", "1 h 30 min"]);
});
