import { expect, it } from "vitest";
import { bookingHref, parseDate, readBookingLink, slotsByPeriod, todayIn } from "./appointments";

it("usa o dia de hoje da unidade", () => {
  const now = new Date("2027-01-05T02:30:00Z");
  expect(todayIn("America/Sao_Paulo", now)).toBe("2027-01-04");
  expect(todayIn("America/Noronha", now)).toBe("2027-01-05");
});

it("ignora datas inválidas no endereço", () => {
  expect(parseDate("2027-01-04")).toBe("2027-01-04");
  expect(parseDate("2027-13-40")).toBeUndefined();
  expect(parseDate("amanhã")).toBeUndefined();
  expect(parseDate(null)).toBeUndefined();
});

it("separa os horários livres por parte do dia", () => {
  const slot = (time: string) => ({ startsAt: `2027-01-04T${time}`, endsAt: "", professionals: [] });
  expect(slotsByPeriod([slot("11:45"), slot("18:00")])).toEqual([
    { label: "Manhã", slots: [slot("11:45")] },
    { label: "Noite", slots: [slot("18:00")] },
  ]);
});

it("leva a escolha para o novo agendamento e lê de volta", () => {
  const link = { clientId: "c1", startsAt: "2027-01-04T09:00", waitlistEntryId: "e1" };
  const href = bookingHref(link);
  expect(readBookingLink(new URL(href, "https://exemplo.local").searchParams)).toEqual(link);
  expect(bookingHref({})).toBe("/agenda/novo");
});
