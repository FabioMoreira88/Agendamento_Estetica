import {
  getAppointment,
  listAppointments,
  listCommissionPayouts,
  listCommissions,
  listMyClients,
  listScheduleBlocks,
  openHealthRecord,
  summarizeCommissions,
  type Appointment,
  type ScheduleBlock,
} from "@agendamento-estetica/api-client";
import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { addDays, type Tone } from "./booking";
import { nextPage, PAGE_SIZE } from "./own-data";

export const AGENDA_KEY = ["agenda"];
export const COMMISSIONS_KEY = ["commissions"];

/** A recepção pode marcar ou cancelar enquanto a agenda está aberta. */
const REFRESH = 60_000;

export const agendaQuery = (professionalId: string, date: string) =>
  queryOptions({
    queryKey: [...AGENDA_KEY, professionalId, date],
    queryFn: async () => {
      // Os bloqueios são procurados com folga, porque cada unidade pode ter um fuso.
      const from = `${addDays(date, -1)}T00:00:00Z`;
      const to = `${addDays(date, 2)}T00:00:00Z`;
      const [appointments, blocks] = await Promise.all([
        listAppointments({ query: { professionalId, from: date, to: date, size: 100 }, throwOnError: true }),
        listScheduleBlocks({ query: { professionalId, from, to, size: 100 }, throwOnError: true }),
      ]);
      return toDay(appointments.data.items, blocks.data.items, professionalId, date);
    },
    refetchInterval: REFRESH,
  });

export type AgendaEntry =
  | { kind: "appointment"; id: string; startsAt: string; endsAt: string; services: string; appointment: Appointment }
  | { kind: "block"; id: string; startsAt: string; endsAt: string; block: ScheduleBlock };

/** O dia de uma pessoa: o que ela atende e quando não atende, em ordem de horário. */
export function toDay(
  appointments: Appointment[],
  blocks: ScheduleBlock[],
  professionalId: string,
  date: string,
): AgendaEntry[] {
  const visits = appointments
    .filter(({ status }) => status !== "CANCELLED")
    .map((appointment): AgendaEntry => {
      const mine = appointment.items.filter(({ professional }) => professional.id === professionalId);
      return {
        kind: "appointment",
        id: appointment.id,
        startsAt: mine[0]?.startsAt ?? appointment.startsAt,
        endsAt: mine.at(-1)?.endsAt ?? appointment.endsAt,
        services: mine.map(({ service }) => service.name).join(", "),
        appointment,
      };
    });
  const pauses = blocks
    .filter(({ startsAt, endsAt }) => startsAt < `${addDays(date, 1)}T00:00` && endsAt > `${date}T00:00`)
    .map((block): AgendaEntry => ({
      kind: "block",
      id: block.id,
      startsAt: block.startsAt,
      endsAt: block.endsAt,
      block,
    }));
  return [...visits, ...pauses].sort((a, b) => a.startsAt.localeCompare(b.startsAt));
}

export const appointmentDetailsQuery = (id: string) =>
  queryOptions({
    queryKey: [...AGENDA_KEY, "details", id],
    queryFn: async () => (await getAppointment({ path: { id }, throwOnError: true })).data,
  });

export const myClientsQuery = (search: string) =>
  infiniteQueryOptions({
    queryKey: ["my-clients", search],
    queryFn: async ({ pageParam }) =>
      (await listMyClients({ query: { search, page: pageParam, size: PAGE_SIZE }, throwOnError: true })).data,
    initialPageParam: 0,
    getNextPageParam: nextPage,
  });

export const visitsQuery = (professionalId: string, clientId: string) =>
  infiniteQueryOptions({
    queryKey: [...AGENDA_KEY, "visits", professionalId, clientId],
    queryFn: async ({ pageParam }) =>
      (
        await listAppointments({
          query: { professionalId, clientId, newestFirst: true, page: pageParam, size: PAGE_SIZE },
          throwOnError: true,
        })
      ).data,
    initialPageParam: 0,
    getNextPageParam: nextPage,
  });

/** Cada consulta vira um registro de leitura, então só abrir a tela consulta. Nada fica na memória depois. */
export const healthRecordQuery = (clientId: string) =>
  queryOptions({
    queryKey: ["health-record", clientId],
    queryFn: async () => (await openHealthRecord({ path: { clientId }, throwOnError: true })).data,
    staleTime: Infinity,
    gcTime: 0,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });

export const commissionSummaryQuery = (until: string) =>
  queryOptions({
    queryKey: [...COMMISSIONS_KEY, "summary", until],
    queryFn: async () => (await summarizeCommissions({ query: { until }, throwOnError: true })).data,
  });

export const commissionsQuery = (professionalId: string) =>
  infiniteQueryOptions({
    queryKey: [...COMMISSIONS_KEY, "list", professionalId],
    queryFn: async ({ pageParam }) =>
      (await listCommissions({ query: { professionalId, page: pageParam, size: PAGE_SIZE }, throwOnError: true }))
        .data,
    initialPageParam: 0,
    getNextPageParam: nextPage,
  });

export const payoutsQuery = (professionalId: string) =>
  infiniteQueryOptions({
    queryKey: [...COMMISSIONS_KEY, "payouts", professionalId],
    queryFn: async ({ pageParam }) =>
      (
        await listCommissionPayouts({
          query: { professionalId, page: pageParam, size: PAGE_SIZE },
          throwOnError: true,
        })
      ).data,
    initialPageParam: 0,
    getNextPageParam: nextPage,
  });

export const STATUS: Record<Appointment["status"], { label: string; tone: Tone }> = {
  PENDING: { label: "Pendente", tone: "waiting" },
  CONFIRMED: { label: "Confirmado", tone: "good" },
  IN_PROGRESS: { label: "Em atendimento", tone: "good" },
  COMPLETED: { label: "Concluído", tone: "neutral" },
  CANCELLED: { label: "Cancelado", tone: "bad" },
  NO_SHOW: { label: "Falta", tone: "bad" },
};
