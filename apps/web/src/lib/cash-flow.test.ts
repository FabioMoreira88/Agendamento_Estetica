import { expect, it } from "vitest";
import { addDays, monthPeriod } from "./cash-flow";

it("encontra o começo e o fim do mês", () => {
  expect(monthPeriod("2028-02-10")).toEqual({ from: "2028-02-01", to: "2028-02-29" });
  expect(monthPeriod("2026-12-31")).toEqual({ from: "2026-12-01", to: "2026-12-31" });
});

it("soma dias na virada do ano", () => {
  expect(addDays("2026-12-28", 30)).toBe("2027-01-27");
});
