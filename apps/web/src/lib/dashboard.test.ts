import { describe, expect, it } from "vitest";
import { intervalsFor, periodShortcuts, pointLabel } from "./dashboard";

describe("periodShortcuts", () => {
  it("atravessa a virada do ano", () => {
    const shortcuts = Object.fromEntries(periodShortcuts("2027-01-03").map(({ label, period }) => [label, period]));
    expect(shortcuts["Últimos 7 dias"]).toEqual({ from: "2026-12-28", to: "2027-01-03" });
    expect(shortcuts["Mês passado"]).toEqual({ from: "2026-12-01", to: "2026-12-31" });
    expect(shortcuts["Este ano"]).toEqual({ from: "2027-01-01", to: "2027-12-31" });
  });
});

describe("intervalsFor", () => {
  it("usa intervalos maiores em períodos maiores", () => {
    expect(intervalsFor({ from: "2027-01-01", to: "2027-01-31" })[0]).toBe("DAY");
    expect(intervalsFor({ from: "2027-01-01", to: "2027-02-28" })[0]).toBe("WEEK");
    expect(intervalsFor({ from: "2027-01-01", to: "2027-12-31" })).not.toContain("DAY");
  });
});

describe("pointLabel", () => {
  it("mostra o dia, a semana ou o mês", () => {
    const revenue = 0;
    expect(pointLabel({ from: "2027-01-04", to: "2027-01-04", revenue }, "DAY")).toBe("04/01");
    expect(pointLabel({ from: "2027-01-04", to: "2027-01-10", revenue }, "WEEK")).toBe("04/01 a 10/01");
    expect(pointLabel({ from: "2027-01-01", to: "2027-01-31", revenue }, "MONTH")).toBe("janeiro de 2027");
  });
});
