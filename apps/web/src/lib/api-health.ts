import "server-only";

const API_URL = process.env.API_INTERNAL_URL ?? "http://localhost:8080";

/** Consulta a API, que só responde OK quando PostgreSQL e Redis também estão disponíveis. */
export async function isApiHealthy(): Promise<boolean> {
  try {
    const response = await fetch(`${API_URL}/actuator/health`, {
      cache: "no-store",
      signal: AbortSignal.timeout(3000),
    });
    return response.ok;
  } catch {
    return false;
  }
}
