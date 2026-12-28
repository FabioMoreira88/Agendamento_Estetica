import { listProfessionals, listServices } from "@agendamento-estetica/api-client";
import { queryOptions } from "@tanstack/react-query";
import { everyPage } from "@/lib/pages";

export const ANY_PROFESSIONAL = "ANY";

export const activeServicesQuery = queryOptions({
  queryKey: ["services", "active"],
  queryFn: () =>
    everyPage((page) => listServices({ query: { active: true, page, size: 100 }, throwOnError: true })),
});

export const professionalsInUnitQuery = (unitId: string) =>
  queryOptions({
    queryKey: ["professionals", "in-unit", unitId],
    queryFn: () =>
      everyPage((page) => listProfessionals({ query: { unitId, active: true, page, size: 100 }, throwOnError: true })),
    enabled: !!unitId,
  });
