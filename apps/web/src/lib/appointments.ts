import type { AvailableSlot } from "@agendamento-estetica/api-client";
import { formatTime } from "@/lib/format";

/** O dia de hoje onde fica a unidade ou, sem unidade, onde está a pessoa. No formato 2027-01-04. */
export function todayIn(timeZone: string | undefined, now = new Date()): string {
  // O formato sueco é o da API.
  return new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone }).format(now);
}

/** Minutos desde a meia-noite, agora, no fuso da unidade. */
export function minutesNowIn(timeZone: string, now = new Date()): number {
  const time = new Intl.DateTimeFormat("sv-SE", { timeStyle: "short", timeZone }).format(now);
  const [hours = 0, minutes = 0] = time.split(":").map(Number);
  return hours * 60 + minutes;
}

/** Lê uma data do endereço da página, que qualquer um pode escrever. */
export function parseDate(value: string | null): string | undefined {
  return value && /^\d{4}-\d{2}-\d{2}$/.test(value) && !Number.isNaN(Date.parse(value)) ? value : undefined;
}

/** Só as partes do dia que têm horário livre. */
export function slotsByPeriod(slots: AvailableSlot[]): { label: string; slots: AvailableSlot[] }[] {
  const between = (from: string, to: string) =>
    slots.filter(({ startsAt }) => formatTime(startsAt) >= from && formatTime(startsAt) < to);
  return [
    { label: "Manhã", slots: between("00:00", "12:00") },
    { label: "Tarde", slots: between("12:00", "18:00") },
    { label: "Noite", slots: between("18:00", "24:00") },
  ].filter((period) => period.slots.length > 0);
}

export type BookingLink = {
  unitId?: string;
  clientId?: string;
  serviceId?: string;
  professionalId?: string;
  /** Data e hora locais ou só a data. */
  startsAt?: string;
  waitlistEntryId?: string;
};

const PARAMS: Record<keyof BookingLink, string> = {
  unitId: "unidade",
  clientId: "cliente",
  serviceId: "servico",
  professionalId: "profissional",
  startsAt: "inicio",
  waitlistEntryId: "espera",
};

/** Endereço do novo agendamento já preenchido. Leva só códigos, nunca nomes. */
export function bookingHref(link: BookingLink): string {
  const params = new URLSearchParams();
  for (const [key, name] of Object.entries(PARAMS)) {
    const value = link[key as keyof BookingLink];
    if (value) params.set(name, value);
  }
  return params.size === 0 ? "/agenda/novo" : `/agenda/novo?${params}`;
}

export function readBookingLink(params: URLSearchParams): BookingLink {
  return Object.fromEntries(
    Object.entries(PARAMS).flatMap(([key, name]) => {
      const value = params.get(name);
      return value ? [[key, value]] : [];
    }),
  );
}
