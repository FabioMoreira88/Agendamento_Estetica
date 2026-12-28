import { useSession } from "./session-provider";

/** O profissional conectado. As telas desta área só existem para quem tem esse cadastro. */
export function useProfessional() {
  const { profile, professional } = useSession();
  return { profile, id: professional?.id ?? "", units: professional?.units ?? [] };
}
