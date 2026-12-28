import {
  getMyProfessional,
  getProfile,
  type OwnProfessional,
  type Profile,
  type TokenResponse,
} from "@agendamento-estetica/api-client";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { createContext, use, useEffect, useState, type ReactNode } from "react";
import { toProblem } from "@/lib/problem";
import { endSession, refreshSession, startSession, watchSession } from "@/lib/session";

type Status = "loading" | "offline" | "out" | "in";

type Session = {
  status: Status;
  profile: Profile | undefined;
  /** Se a pessoa usa a área do cliente. */
  isClient: boolean;
  /** O cadastro de quem atende, ou nulo quando a pessoa não é um profissional. */
  professional: OwnProfessional | null;
  enter: (tokens: TokenResponse) => Promise<void>;
  leave: () => Promise<void>;
  retry: () => void;
};

const SessionContext = createContext<Session | undefined>(undefined);

export const PROFILE_KEY = ["profile"];

export function useSession(): Session {
  const session = use(SessionContext);
  if (!session) throw new Error("useSession fora do SessionProvider");
  return session;
}

export function SessionProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [active, setActive] = useState<boolean>();
  const [offline, setOffline] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let current = true;
    refreshSession().then((result) => {
      if (!current) return;
      setOffline(result === "unavailable");
      if (result !== "unavailable") setActive(result === "active");
    });
    return () => {
      current = false;
    };
  }, [attempt]);

  // Outra pessoa pode entrar no mesmo aparelho, então nada da sessão anterior fica na memória.
  useEffect(
    () =>
      watchSession(() => {
        queryClient.clear();
        setActive(false);
      }),
    [queryClient],
  );

  const profile = useQuery({
    queryKey: PROFILE_KEY,
    queryFn: async () => (await getProfile({ throwOnError: true })).data,
    enabled: active === true,
  });

  const isClient = profile.data?.access.some(({ role }) => role === "CLIENT") ?? false;
  const professional = useQuery({
    queryKey: ["professional"],
    queryFn: loadProfessional,
    enabled: active === true && !!profile.data && !isClient,
  });
  const area = isClient || professional.data !== undefined;

  const status: Status =
    active === false
      ? "out"
      : offline || (profile.isError && !profile.data) || (professional.isError && !area)
        ? "offline"
        : active && profile.data && area
          ? "in"
          : "loading";

  return (
    <SessionContext
      value={{
        status,
        profile: active ? profile.data : undefined,
        isClient,
        professional: professional.data ?? null,
        enter: async (tokens) => {
          queryClient.clear();
          await startSession(tokens);
          setActive(true);
        },
        leave: async () => {
          await endSession();
          queryClient.clear();
          setActive(false);
        },
        retry: () => {
          setOffline(false);
          if (active) {
            profile.refetch();
            if (professional.isError) professional.refetch();
          } else setAttempt((previous) => previous + 1);
        },
      }}
    >
      {children}
    </SessionContext>
  );
}

async function loadProfessional(): Promise<OwnProfessional | null> {
  try {
    return (await getMyProfessional({ throwOnError: true })).data;
  } catch (error) {
    if (toProblem(error).status === 404) return null;
    throw error;
  }
}
