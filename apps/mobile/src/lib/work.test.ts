import type { Appointment, Profile, ScheduleBlock } from "@agendamento-estetica/api-client";
import { describe, expect, it, vi } from "vitest";
import { canInUnit } from "./access";
import { toDay } from "./work";

vi.mock("@agendamento-estetica/api-client", () => ({}));

const item = (professionalId: string, from: string, to: string, name: string) => ({
  professional: { id: professionalId, name: professionalId },
  service: { id: name, name },
  startsAt: `2027-01-04T${from}`,
  endsAt: `2027-01-04T${to}`,
});
const visit = (id: string, status: Appointment["status"], ...items: ReturnType<typeof item>[]) =>
  ({ id, status, startsAt: items[0]!.startsAt, endsAt: items.at(-1)!.endsAt, items }) as unknown as Appointment;
const block = (id: string, startsAt: string, endsAt: string) => ({ id, startsAt, endsAt }) as ScheduleBlock;

describe("agenda do profissional", () => {
  it("mostra só a parte da pessoa, junta os bloqueios do dia e omite os cancelados", () => {
    const day = toDay(
      [
        visit("a", "CONFIRMED", item("bia", "09:00", "10:00", "Facial"), item("ana", "10:00", "10:30", "Massagem")),
        visit("b", "CANCELLED", item("ana", "08:00", "08:30", "Facial")),
      ],
      [
        block("almoco", "2027-01-04T09:30", "2027-01-04T10:00"),
        block("ontem", "2027-01-03T09:00", "2027-01-04T00:00"),
        block("ferias", "2027-01-01T00:00", "2027-01-05T00:00"),
      ],
      "ana",
      "2027-01-04",
    );
    expect(day.map(({ id, startsAt }) => [id, startsAt.slice(11)])).toEqual([
      ["ferias", "00:00"],
      ["almoco", "09:30"],
      ["a", "10:00"],
    ]);
    expect(day.at(-1)).toMatchObject({ services: "Massagem", endsAt: "2027-01-04T10:30" });
  });

  it("confere a permissão na unidade", () => {
    const profile = { access: [{ role: "PROFESSIONAL", unitId: "a", permissions: ["schedule-block:own"] }] };
    const can = (unitId?: string) => canInUnit(profile as Profile, ["schedule-block:own"], unitId);
    expect([can("a"), can("b"), can()]).toEqual([true, false, true]);
  });
});
