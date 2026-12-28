import { listAppointments } from "@agendamento-estetica/api-client";

/** Pedidos do aplicativo que esperam a recepção. Os que passaram do dia sem resposta ficam só na agenda daquele dia. */
export const requestsQuery = (query: { unitId: string | undefined; from: string }, page: number, size: number) => ({
  queryKey: ["appointments", "requests", query, page, size],
  queryFn: async () =>
    (await listAppointments({ query: { ...query, requested: true, page, size }, throwOnError: true })).data,
  staleTime: 0,
  refetchInterval: 60_000,
});
