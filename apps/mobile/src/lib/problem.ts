import type { ApiProblem } from "@agendamento-estetica/api-client";

const UNAVAILABLE: ApiProblem = {
  title: "Unavailable",
  status: 0,
  code: "INTERNAL_ERROR",
  detail: "Não foi possível falar com o servidor. Confira sua internet e tente novamente.",
};

/** Converte qualquer falha em um erro da API, inclusive queda de rede e páginas de erro do servidor. */
export function toProblem(error: unknown): ApiProblem {
  return typeof error === "object" && error !== null && "code" in error && "detail" in error
    ? (error as ApiProblem)
    : UNAVAILABLE;
}

export function fieldError(error: unknown, field: string): string | undefined {
  if (!error) return undefined;
  return toProblem(error).fields?.find((problem) => problem.field === field)?.message;
}
