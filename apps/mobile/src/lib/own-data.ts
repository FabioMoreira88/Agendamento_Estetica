import {
  getMyAppointment,
  getMyBalance,
  getMyNoticeSetting,
  listMyAppointments,
  listMyConsents,
  listMyPackages,
  listMySales,
} from "@agendamento-estetica/api-client";
import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";

export const PAGE_SIZE = 20;

type Page<T> = { items: T[]; page: number; totalPages: number };

export const nextPage = <T>({ page, totalPages }: Page<T>) => (page + 1 < totalPages ? page + 1 : undefined);

/** Agendar, remarcar e cancelar mudam os horários e os sinais, então as telas releem os dois. */
export const APPOINTMENTS_KEY = ["appointments"];
export const BALANCE_KEY = ["balance"];

export const upcomingQuery = queryOptions({
  queryKey: [...APPOINTMENTS_KEY, "upcoming"],
  queryFn: async () =>
    (await listMyAppointments({ query: { upcoming: true, size: 100 }, throwOnError: true })).data.items,
});

export const historyQuery = infiniteQueryOptions({
  queryKey: [...APPOINTMENTS_KEY, "history"],
  queryFn: async ({ pageParam }) =>
    (await listMyAppointments({ query: { upcoming: false, page: pageParam, size: PAGE_SIZE }, throwOnError: true }))
      .data,
  initialPageParam: 0,
  getNextPageParam: nextPage,
});

export const appointmentQuery = (id: string) =>
  queryOptions({
    queryKey: [...APPOINTMENTS_KEY, id],
    queryFn: async () => (await getMyAppointment({ path: { id }, throwOnError: true })).data,
  });

export const salesQuery = infiniteQueryOptions({
  queryKey: ["sales"],
  queryFn: async ({ pageParam }) =>
    (await listMySales({ query: { page: pageParam, size: PAGE_SIZE }, throwOnError: true })).data,
  initialPageParam: 0,
  getNextPageParam: nextPage,
});

export const balanceQuery = queryOptions({
  queryKey: BALANCE_KEY,
  queryFn: async () => (await getMyBalance({ throwOnError: true })).data,
});

export const packagesQuery = queryOptions({
  queryKey: ["packages"],
  queryFn: async () => (await listMyPackages({ throwOnError: true })).data,
});

export const consentsQuery = queryOptions({
  queryKey: ["consents"],
  queryFn: async () => (await listMyConsents({ throwOnError: true })).data,
});

export const noticeSettingQuery = queryOptions({
  queryKey: ["notice-setting"],
  queryFn: async () => (await getMyNoticeSetting({ throwOnError: true })).data,
});
