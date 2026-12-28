import { expect, it } from "vitest";
import { monthsBetween, referenceMonthOptions, shiftMonth } from "./payable";

it("conta e soma meses na virada do ano", () => {
  expect(monthsBetween("2027-01-31", "2026-12")).toBe(-1);
  expect(monthsBetween("2026-12", "2027-02")).toBe(2);
  expect(shiftMonth("2027-01-31", -1)).toBe("2026-12");
  expect(shiftMonth("2026-12", 1)).toBe("2027-01");
});

it("oferece os meses em volta do vencimento e o que já estava escolhido", () => {
  const options = referenceMonthOptions("2027-01-10", -5);
  expect(options).toHaveLength(8);
  expect(options[0]).toEqual({ value: "-5", label: "agosto de 2026" });
  expect(options).toContainEqual({ value: "0", label: "janeiro de 2027 (mês do vencimento)" });
});
