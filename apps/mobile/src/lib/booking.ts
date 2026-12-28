import {
  listOnlineServices,
  listOnlineUnits,
  searchOwnAvailability,
  type AvailableSlot,
  type OwnAppointment,
} from "@agendamento-estetica/api-client";
import { queryOptions } from "@tanstack/react-query";

export const unitsQuery = queryOptions({
  queryKey: ["units"],
  queryFn: async () => (await listOnlineUnits({ throwOnError: true })).data,
});

export const servicesQuery = (unitId: string) =>
  queryOptions({
    queryKey: ["services", unitId],
    queryFn: async () => (await listOnlineServices({ query: { unitId }, throwOnError: true })).data,
    enabled: !!unitId,
  });

/** O que o cliente quer marcar. Sem profissional, qualquer um serve. */
export type Wish = { unitId: string; items: { serviceId: string; professionalId?: string }[]; appointmentId?: string };

/** Os horários mudam a cada marcação, então nunca vêm da memória. */
export const slotsQuery = (wish: Wish, date: string) =>
  queryOptions({
    queryKey: ["slots", wish, date],
    queryFn: async () => (await searchOwnAvailability({ body: { ...wish, date }, throwOnError: true })).data,
    staleTime: 0,
    gcTime: 0,
  });

export function addDays(date: string, days: number): string {
  const day = new Date(`${date}T00:00:00Z`);
  day.setUTCDate(day.getUTCDate() + days);
  return day.toISOString().slice(0, 10);
}

/** O dia de hoje no fuso da unidade, que pode não ser o do aparelho. */
export function todayIn(timeZone: string, now = new Date()): string {
  const parts = new Intl.DateTimeFormat("en-US", { timeZone, year: "numeric", month: "2-digit", day: "2-digit" })
    .formatToParts(now)
    .reduce<Record<string, string>>((all, { type, value }) => ({ ...all, [type]: value }), {});
  return `${parts.year}-${parts.month}-${parts.day}`;
}

const PERIODS = [
  { label: "Manhã", until: "12:00" },
  { label: "Tarde", until: "18:00" },
  { label: "Noite", until: "24:00" },
];

export function byPeriod(slots: AvailableSlot[]) {
  let from = "00:00";
  return PERIODS.map(({ label, until }) => {
    const start = from;
    from = until;
    const inPeriod = slots.filter(({ startsAt }) => {
      const time = startsAt.slice(11, 16);
      return time >= start && time < until;
    });
    return { label, slots: inPeriod };
  }).filter((period) => period.slots.length > 0);
}

export type Tone = "good" | "waiting" | "bad" | "neutral";

/** Como o cliente entende a situação. Um pedido sem resposta que já passou não foi confirmado. */
export function describeStatus(
  { status, awaitingReply, endsAt, unit }: OwnAppointment,
  now = new Date(),
): { label: string; tone: Tone } {
  if (awaitingReply) {
    return endsAt < localNow(unit.timeZone, now)
      ? { label: "Não confirmado", tone: "neutral" }
      : { label: "Aguardando confirmação", tone: "waiting" };
  }
  switch (status) {
    case "PENDING":
      return { label: "Marcado", tone: "good" };
    case "CONFIRMED":
      return { label: "Confirmado", tone: "good" };
    case "IN_PROGRESS":
      return { label: "Em atendimento", tone: "good" };
    case "COMPLETED":
      return { label: "Concluído", tone: "neutral" };
    case "CANCELLED":
      return { label: "Cancelado", tone: "bad" };
    case "NO_SHOW":
      return { label: "Falta", tone: "bad" };
  }
}

function localNow(timeZone: string, now: Date): string {
  const time = new Intl.DateTimeFormat("en-GB", { timeZone, hour: "2-digit", minute: "2-digit", hourCycle: "h23" });
  return `${todayIn(timeZone, now)}T${time.format(now)}`;
}

/** Cada serviço com quem foi escolhido para ele, na mesma ordem em que foram pedidos. */
export function bookedItems(services: { id: string }[], { professionals }: AvailableSlot) {
  return services.map(({ id }, index) => ({ serviceId: id, professionalId: professionals[index]!.id }));
}
