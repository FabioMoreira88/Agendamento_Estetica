import type { OwnAppointment } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";
import { addDays, byPeriod, describeStatus, todayIn } from "./booking";
import { dayParts, formatAddress, formatDay, formatDuration, formatMoment } from "./format";

const slot = (time: string) => ({ startsAt: `2027-01-04T${time}`, endsAt: `2027-01-04T${time}`, professionals: [] });
const visit = (change: Partial<OwnAppointment>) =>
  ({
    status: "PENDING",
    awaitingReply: false,
    endsAt: "2027-01-04T11:00",
    unit: { timeZone: "America/Sao_Paulo" },
    ...change,
  }) as OwnAppointment;

describe("agendamento", () => {
  it("usa o dia da unidade, e não o do aparelho", () => {
    const lateEvening = new Date("2027-01-05T01:30:00Z");
    expect(todayIn("America/Sao_Paulo", lateEvening)).toBe("2027-01-04");
    expect(todayIn("UTC", lateEvening)).toBe("2027-01-05");
  });

  it("soma dias passando pelo fim do mês", () => {
    expect(addDays("2027-02-27", 2)).toBe("2027-03-01");
  });

  it("separa os horários por período e omite os vazios", () => {
    const periods = byPeriod([slot("09:00"), slot("11:45"), slot("18:00")]);
    expect(periods.map(({ label, slots }) => [label, slots.length])).toEqual([
      ["Manhã", 2],
      ["Noite", 1],
    ]);
  });

  it("só diz que está marcado o que a recepção aceitou", () => {
    const before = new Date("2027-01-04T13:00:00Z");
    const after = new Date("2027-01-04T15:00:00Z");
    expect(describeStatus(visit({ awaitingReply: true }), before).label).toBe("Aguardando confirmação");
    expect(describeStatus(visit({ awaitingReply: true }), after).label).toBe("Não confirmado");
    expect(describeStatus(visit({}), before).label).toBe("Marcado");
  });
});

describe("formatos", () => {
  it("mostra datas sem mudar de dia", () => {
    expect(formatDay("2027-01-04")).toBe("segunda-feira, 4 de janeiro");
    expect(formatMoment("2027-01-04T10:30")).toBe("segunda-feira, 4 de janeiro, às 10:30");
    expect(dayParts("2027-01-04")).toEqual({ weekday: "seg", day: "4", month: "jan" });
  });

  it("mostra duração e endereço", () => {
    expect([formatDuration(45), formatDuration(60), formatDuration(90)]).toEqual(["45 min", "1 h", "1 h 30 min"]);
    expect(formatAddress({ street: "Rua A", number: "10", city: "Santos", state: "SP" })).toBe("Rua A, 10, Santos - SP");
  });
});
