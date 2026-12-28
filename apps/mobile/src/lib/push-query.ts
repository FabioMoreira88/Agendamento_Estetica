import { queryOptions } from "@tanstack/react-query";
import { syncPush } from "./push";

/** Se este celular recebe os avisos. Ler também acerta o registro no servidor. */
export const pushQuery = queryOptions({ queryKey: ["push"], queryFn: syncPush });
