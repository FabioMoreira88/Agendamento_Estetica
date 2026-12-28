import { expect, it } from "vitest";
import { addMonths, monthDays, openStarts, spanInDay, visibleHours, weekOf, workSpans } from "./calendar";

it("monta a semana de segunda a domingo", () => {
  expect(weekOf("2027-01-03")).toEqual([
    "2026-12-28", "2026-12-29", "2026-12-30", "2026-12-31", "2027-01-01", "2027-01-02", "2027-01-03",
  ]);
  expect(weekOf("2027-01-04")[0]).toBe("2027-01-04");
});

it("cobre o mês com semanas inteiras", () => {
  // Fevereiro de 2027 começa em uma segunda e tem 28 dias.
  expect(monthDays("2027-02-10")).toHaveLength(28);
  const may = monthDays("2027-05-31");
  expect(may).toHaveLength(42);
  expect([may[0], may.at(-1)]).toEqual(["2027-04-26", "2027-06-06"]);
});

it("anda por meses sem pular os mais curtos", () => {
  expect(addMonths("2027-01-31", 1)).toBe("2027-02-28");
  expect(addMonths("2027-01-15", -1)).toBe("2026-12-15");
});

it("recorta no dia o bloqueio que atravessa a meia-noite", () => {
  const block = { startsAt: "2027-01-04T14:00", endsAt: "2027-01-06T00:00" };
  expect(spanInDay(block, "2027-01-03")).toBeUndefined();
  expect(spanInDay(block, "2027-01-04")).toEqual({ from: 840, to: 1440 });
  expect(spanInDay(block, "2027-01-05")).toEqual({ from: 0, to: 1440 });
  expect(spanInDay(block, "2027-01-06")).toBeUndefined();
});

it("mostra só as horas usadas", () => {
  const professional = {
    id: "a",
    name: "Ana",
    workPeriods: [{ day: "MONDAY" as const, startsAt: "09:30", endsAt: "12:15" }],
  };
  expect(workSpans({ date: "2027-01-05", professional })).toEqual([]);
  expect(visibleHours(workSpans({ date: "2027-01-04", professional }))).toEqual({ from: 540, to: 780 });
  expect(visibleHours([])).toEqual({ from: 480, to: 1080 });
});

it("oferece meias horas de trabalho livres e futuras", () => {
  const work = [{ from: 540, to: 720 }];
  expect(openStarts(work, [{ from: 585, to: 630 }], 0)).toEqual([540, 630, 660, 690]);
  expect(openStarts(work, [], 661)).toEqual([690]);
});
