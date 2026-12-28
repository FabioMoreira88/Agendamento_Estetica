import { listResourceTypes, listServiceCategories } from "@agendamento-estetica/api-client";
import { queryOptions } from "@tanstack/react-query";

export const serviceCategoriesQuery = queryOptions({
  queryKey: ["service-categories"],
  queryFn: async () => (await listServiceCategories({ throwOnError: true })).data,
});

export const resourceTypesQuery = queryOptions({
  queryKey: ["resource-types"],
  queryFn: async () => (await listResourceTypes({ throwOnError: true })).data,
});
