import { useState } from "react";

/** Página atual de uma lista. Trocar de unidade volta para a primeira, que pode ser a única. */
export function usePage(unitId: string | undefined) {
  const [page, setPage] = useState(0);
  const [pageUnit, setPageUnit] = useState(unitId);
  if (pageUnit !== unitId) {
    setPageUnit(unitId);
    setPage(0);
  }
  return [page, setPage] as const;
}
