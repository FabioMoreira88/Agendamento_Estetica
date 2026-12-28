import { expect, it } from "vitest";
import { blockPeriod, copyDay, formatBlock, workDays } from "./schedule";

it("bloqueia dias inteiros até a meia-noite seguinte, inclusive na virada do ano", () => {
  const block = blockPeriod("2026-12-24", "2026-12-31");
  expect(block).toEqual({ startsAt: "2026-12-24T00:00", endsAt: "2027-01-01T00:00" });
  expect(formatBlock(block)).toBe("24/12/2026 a 31/12/2026");
  expect(formatBlock(blockPeriod("2027-04-21", "2027-04-21"))).toBe("21/04/2027, dia inteiro");
});

it("mostra os horários quando o bloqueio não é de dias inteiros", () => {
  const times = { from: "09:00", to: "10:30" };
  expect(formatBlock(blockPeriod("2027-03-01", "2027-03-01", times))).toBe("01/03/2027, 09:00 às 10:30");
  expect(formatBlock(blockPeriod("2027-03-01", "2027-03-02", times))).toBe(
    "01/03/2027, 09:00 até 02/03/2027, 10:30",
  );
});

it("agrupa os horários da unidade por dia, na ordem da semana", () => {
  const period = { unitId: "a", startsAt: "09:00", endsAt: "12:00" };
  const days = workDays(
    [
      { ...period, day: "FRIDAY" },
      { ...period, day: "MONDAY" },
      { ...period, day: "MONDAY", unitId: "b" },
    ],
    "a",
  );
  expect(days.map(({ day, periods }) => [day, periods.length])).toEqual([
    ["MONDAY", 1],
    ["FRIDAY", 1],
  ]);
});

it("copia um dia por cima dos outros", () => {
  const copied = copyDay(
    [
      { day: "MONDAY", startsAt: "09:00", endsAt: "12:00" },
      { day: "TUESDAY", startsAt: "20:00", endsAt: "21:00" },
      { day: "SATURDAY", startsAt: "08:00", endsAt: "10:00" },
    ],
    "MONDAY",
    ["TUESDAY"],
  );
  expect(copied).toEqual([
    { day: "MONDAY", startsAt: "09:00", endsAt: "12:00" },
    { day: "SATURDAY", startsAt: "08:00", endsAt: "10:00" },
    { day: "TUESDAY", startsAt: "09:00", endsAt: "12:00" },
  ]);
});
